package com.uxplima.levels.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.application.ClaimReward;
import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.levels.application.port.RewardLedger;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.ClaimMode;
import com.uxplima.levels.domain.Reward;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class RewardsMenu {

    public static final String MENU = "rewards";

    public static final int ROWS = 6;

    private static final MiniMessage MARKUP = MiniMessage.miniMessage();

    private final Windows windows;
    private final RulesSource rules;
    private final ViewProgress views;
    private final RewardLedger ledger;
    private final ClaimReward claim;
    private final Scheduler scheduler;
    private final Messages messages;

    public RewardsMenu(
            MenuBindings bindings,
            Windows windows,
            RulesSource rules,
            ViewProgress views,
            RewardLedger ledger,
            ClaimReward claim,
            Scheduler scheduler,
            Messages messages) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.views = Objects.requireNonNull(views, "views");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.claim = Objects.requireNonNull(claim, "claim");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("levels:rewards", RewardsMenu::rows);
        bindings.action("levels:claim", this::claimClicked);
        registerRewardValues(bindings);
    }

    public void open(Player player, Track track) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        scheduler.async(() -> {
            Set<String> claimed = ledger.claimed(player.getUniqueId(), track.id());
            int level = views.of(player.getUniqueId(), track.id())
                    .map(ViewProgress.View::level)
                    .orElse(0);
            List<Rows.RewardRow> rows = page(track, level, claimed);
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    windows.open(player, MENU, new Rows.Page.Rewards(track, rows));
                }
            });
        });
    }

    private List<Rows.RewardRow> page(Track track, int level, Set<String> claimed) {
        List<Rows.RewardRow> rows = new ArrayList<>();
        for (Reward reward : rules.current().rewardsOf(track.id())) {
            rows.add(new Rows.RewardRow(rows.size(), reward, level, claimed.contains(reward.claimKey())));
        }
        return List.copyOf(rows);
    }

    private static List<Rows.RewardRow> rows(MenuContext context) {
        return context.subject(Rows.Page.Rewards.class).rows();
    }

    private void claimClicked(MenuActionContext context) {
        Optional<Rows.RewardRow> row = Rows.rewardRowOf(context.context());
        if (row.isEmpty()) {
            return;
        }
        Track track = context.subject(Rows.Page.Rewards.class).track();
        Player player = context.player();
        String key = row.get().reward().claimKey();
        scheduler.async(() -> {
            ClaimReward.Outcome outcome = claim.run(player.getUniqueId(), track.id(), key);
            scheduler.entity(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                report(player, outcome, row.get());
                open(player, track);
            });
        });
    }

    private void registerRewardValues(MenuBindings bindings) {
        bindings.placeholder(
                "reward",
                context -> row(context)
                        .map(row ->
                                TrackText.read(context.viewer(), row.reward().name()))
                        .orElse(""));
        bindings.placeholder(
                "reward_icon",
                context -> row(context).map(row -> row.reward().icon()).orElse(""));
        bindings.placeholder(
                "reward_id",
                context -> row(context).map(row -> row.reward().id()).orElse(""));
        bindings.placeholder(
                "reward_level",
                context -> row(context)
                        .map(row -> String.valueOf(row.reward().level()))
                        .orElse(""));
        bindings.placeholder(
                "reward_position",
                context -> row(context).map(row -> String.valueOf(row.index())).orElse(""));
        bindings.placeholder(
                "reward_taken",
                context -> row(context).map(row -> String.valueOf(row.taken())).orElse(""));
        bindings.placeholder("reward_description", this::describe);
        bindings.placeholder("reward_state", context -> word(context, RewardsMenu::stateOf));
        bindings.placeholder("reward_action", context -> word(context, RewardsMenu::actionOf));
    }

    private String describe(MenuContext context) {
        Optional<Rows.RewardRow> row = row(context);
        if (row.isEmpty()) {
            return "";
        }
        List<String> written = row.get().reward().lore();
        if (!written.isEmpty()) {
            return String.join(
                    "\n",
                    written.stream()
                            .map(line -> TrackText.read(context.viewer(), line))
                            .toList());
        }
        return MARKUP.serialize(messages.render(context.viewer(), Keys.MENU_REWARD_DEFAULT_DESCRIPTION));
    }

    private String word(MenuContext context, Function<Rows.RewardRow, Keys> of) {
        return row(context)
                .map(row -> MARKUP.serialize(messages.render(context.viewer(), of.apply(row))))
                .orElse("");
    }

    private static Optional<Rows.RewardRow> row(MenuContext context) {
        return Rows.rewardRowOf(context);
    }

    private void report(Player player, ClaimReward.Outcome outcome, Rows.RewardRow row) {
        TagResolver[] tags = tagsOf(row, player);
        switch (outcome) {
            case ClaimReward.Outcome.Claimed ignored -> messages.send(player, Keys.REWARD_CLAIMED, tags);
            case ClaimReward.Outcome.AlreadyClaimed ignored -> messages.send(player, Keys.REWARD_ALREADY_CLAIMED, tags);
            case ClaimReward.Outcome.NotReached ignored -> messages.send(player, Keys.REWARD_NOT_REACHED, tags);
            case ClaimReward.Outcome.NotClaimable ignored -> messages.send(player, Keys.REWARD_NOT_CLAIMABLE, tags);
            case ClaimReward.Outcome.UnknownReward ignored -> messages.send(player, Keys.UNKNOWN_REWARD, tags);
            case ClaimReward.Outcome.UnknownTrack ignored -> messages.send(player, Keys.UNKNOWN_TRACK, tags);
        }
    }

    static TagResolver[] tagsOf(Rows.RewardRow row, Audience reader) {
        return new TagResolver[] {
            Text.placeholder("level", String.valueOf(row.reward().level())),
            Text.placeholder("held", String.valueOf(row.level())),
            Text.component(
                    "reward", Text.mini(TrackText.read(reader, row.reward().name()))),
            Text.placeholder("track", row.reward().track().value()),
        };
    }

    static Keys stateOf(Rows.RewardRow row) {
        if (row.taken()) {
            return Keys.MENU_REWARD_STATE_CLAIMED;
        }
        if (!row.reward().isReachedAt(row.level())) {
            return Keys.MENU_REWARD_STATE_LOCKED;
        }
        return row.reward().claim() == ClaimMode.AUTOMATIC
                ? Keys.MENU_REWARD_STATE_AUTOMATIC
                : Keys.MENU_REWARD_STATE_READY;
    }

    static Keys actionOf(Rows.RewardRow row) {
        if (row.taken()) {
            return Keys.MENU_REWARD_ACTION_CLAIMED;
        }
        if (!row.reward().isReachedAt(row.level())) {
            return Keys.MENU_REWARD_ACTION_LOCKED;
        }
        return row.reward().claim() == ClaimMode.AUTOMATIC
                ? Keys.MENU_REWARD_ACTION_AUTOMATIC
                : Keys.MENU_REWARD_ACTION_CLAIM;
    }
}
