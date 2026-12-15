package com.uxplima.levels.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.levels.application.port.RewardActions;
import com.uxplima.levels.domain.Reward;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class ActionListRewards implements RewardActions {

    private final Server server;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Wallet wallet;
    private final Styler styler;

    public ActionListRewards(Server server, Scheduler scheduler, Wallet wallet, Messages messages, Styler styler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public void give(UUID player, Reward reward) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(reward, "reward");
        Player online = server.getPlayer(player);
        if (online == null || reward.actions().isEmpty()) {
            return;
        }
        List<String> lines = reward.actions();
        scheduler.entity(online, () -> {
            ActionContext context = contextFor(online);
            for (String line : lines) {
                fill(line, online).ifPresent(named -> runOne(named, context));
            }
        });
    }

    private void runOne(String line, ActionContext context) {
        try {
            ActionList.parse(List.of(line)).run(context);
        } catch (IllegalArgumentException unreadable) {
            server.getLogger()
                    .warning("This line of a reward cannot be read, so it did nothing: " + line + " ("
                            + unreadable.getMessage() + ")");
        } catch (ActionCostException unaffordable) {
            server.getLogger()
                    .fine("This line of a reward asked for a cost the player could not pay: " + line + " ("
                            + unaffordable.getMessage() + ")");
        }
    }

    private Optional<String> fill(String line, Player player) {
        Optional<String> named = NameFill.into(line, player.getName());
        if (named.isEmpty()) {
            server.getLogger()
                    .warning(player.getName() + " is not a name an account can have, so this line of a reward was"
                            + " skipped: " + line);
        }
        return named;
    }

    private ActionContext contextFor(Player player) {
        return ActionContext.builder(Operands.standard())
                .style(line -> styler.tokens(line, messages.localeOf(player)))
                .words(path -> MiniMessage.miniMessage().serialize(messages.render(player, MessageKey.of(path, path))))
                .perReader(
                        (each, path) ->
                                MiniMessage.miniMessage().serialize(messages.render(each, MessageKey.of(path, path))),
                        (each, line) -> styler.tokens(line, messages.localeOf(each)))
                .player(player)
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .broadcast(server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .later(takesTheBarDown(player))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
