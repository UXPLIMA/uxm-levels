package com.uxplima.levels.adapter.inbound.gui;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.levels.adapter.PrestigeReport;
import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.application.RunPrestige;
import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.PrestigeRule;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;

public final class PrestigeMenu {

    public static final String MENU = "prestige";

    public static final int ROWS = 3;

    private final Windows windows;
    private final RulesSource rules;
    private final RunPrestige prestige;
    private final Scheduler scheduler;
    private final Messages messages;

    public PrestigeMenu(
            MenuBindings bindings,
            Windows windows,
            RulesSource rules,
            RunPrestige prestige,
            Scheduler scheduler,
            Messages messages) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.prestige = Objects.requireNonNull(prestige, "prestige");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("levels:prestige", this::prestigeClicked);
        registerPrestigeValues(bindings);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        windows.open(player, MENU, null);
    }

    private void prestigeClicked(MenuActionContext context) {
        Optional<ViewProgress.View> view = Rows.viewOf(context.context());
        if (view.isEmpty()) {
            return;
        }
        Player player = context.player();
        ViewProgress.View clicked = view.get();
        scheduler.async(() -> {
            RunPrestige.Outcome outcome =
                    prestige.run(player.getUniqueId(), clicked.track().id());
            scheduler.entity(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                report(player, clicked, outcome);
                open(player);
            });
        });
    }

    private void registerPrestigeValues(MenuBindings bindings) {
        bindings.placeholder("prestige_maximum", context -> ofRule(context, rule -> text(rule.maximumPrestige())));
        bindings.placeholder("prestige_level", this::requiredLevel);
        bindings.placeholder(
                "prestige_experience", context -> ofRule(context, rule -> Numbers.grouped(rule.experienceCost())));
        bindings.placeholder("prestige_cost", context -> ofRule(context, rule -> TrackText.decimal(rule.moneyCost())));
        bindings.placeholder("prestige_multiplier", this::nextMultiplier);
        bindings.placeholder("prestige_badge", this::nextBadge);
        bindings.placeholder("prestige_ready", this::ready);
    }

    private String requiredLevel(MenuContext context) {
        return Rows.viewOf(context)
                .map(view -> text(Math.min(rule().requiredLevel(), view.maximumLevel())))
                .orElse("");
    }

    private String nextMultiplier(MenuContext context) {
        return Rows.viewOf(context)
                .map(view -> TrackText.decimal(rule().multiplierAt(view.prestige() + 1)))
                .orElse("");
    }

    private String nextBadge(MenuContext context) {
        return Rows.viewOf(context)
                .map(view -> rule().badgeAt(view.prestige() + 1))
                .orElse("");
    }

    private String ready(MenuContext context) {
        return Rows.viewOf(context).map(this::allows).map(String::valueOf).orElse("");
    }

    private boolean allows(ViewProgress.View view) {
        PrestigeRule rule = rule();
        return rule.hasRoom(view.progress())
                && view.level() >= Math.min(rule.requiredLevel(), view.maximumLevel())
                && view.experience() >= rule.experienceCost();
    }

    private String ofRule(MenuContext context, Function<PrestigeRule, String> of) {
        return Rows.viewOf(context).map(view -> of.apply(rule())).orElse("");
    }

    private PrestigeRule rule() {
        return rules.current().prestige();
    }

    private void report(Player player, ViewProgress.View view, RunPrestige.Outcome outcome) {
        PrestigeReport.send(messages, player, view.track(), outcome);
    }

    private static String text(int number) {
        return String.valueOf(number);
    }
}
