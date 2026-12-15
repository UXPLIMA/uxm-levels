package com.uxplima.levels.adapter.inbound.command;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.application.AdjustExperience;
import com.uxplima.levels.application.GrantBoost;
import com.uxplima.levels.application.GrantExperience;
import com.uxplima.levels.application.ResetPlayer;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.LevelChange;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmlevels", description = "Administer uxmLevels")
public final class AdminCommand {

    public static final String KEY = "uxmlevels";

    private final Runnable reload;
    private final RulesSource rules;
    private final GrantExperience grants;
    private final AdjustExperience adjustments;
    private final GrantBoost boosts;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Server server;
    private final String version;

    private final Supplier<List<HealthCheck>> health;
    private final ResetPlayer reset;

    public AdminCommand(
            Runnable reload,
            RulesSource rules,
            GrantExperience grants,
            AdjustExperience adjustments,
            GrantBoost boosts,
            Messages messages,
            Scheduler scheduler,
            Server server,
            String version,
            Supplier<List<HealthCheck>> health,
            ResetPlayer reset) {
        this.reload = Objects.requireNonNull(reload, "reload");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.grants = Objects.requireNonNull(grants, "grants");
        this.adjustments = Objects.requireNonNull(adjustments, "adjustments");
        this.boosts = Objects.requireNonNull(boosts, "boosts");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.version = Objects.requireNonNull(version, "version");
        this.health = Objects.requireNonNull(health, "health");
        this.reset = Objects.requireNonNull(reset, "reset");
    }

    @Subcommand("")
    @Permission("uxmlevels.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Read the configuration and the content again")
    @Permission("uxmlevels.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            reload.run();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Read the version this server runs")
    @Permission("uxmlevels.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "give", fallbackName = "give", description = "Add experience")
    @Permission("uxmlevels.admin.give")
    public void give(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("track") @SuggestUsing(TrackSuggestions.KEY) String trackId,
            @Arg(value = "amount", min = 1) long amount) {
        run(sender, name, trackId, (who, target, track) -> {
            GrantExperience.Outcome outcome = grants.run(target, track.id(), amount, GrantExperience.Scaling.EXACT);
            switch (outcome) {
                case GrantExperience.Outcome.Granted granted -> {
                    messages.send(who, Keys.GAVE, moved(name, track, granted.granted(), who));
                    tellLevelUp(target, track, granted.change());
                }
                case GrantExperience.Outcome.CappedOut ignored ->
                    messages.send(who, Keys.HOURLY_CAP_REACHED, TrackText.tagsOf(track, who));
                case GrantExperience.Outcome.UnknownTrack ignored ->
                    messages.send(who, Keys.UNKNOWN_TRACK, Text.placeholder("track", trackId));
            }
        });
    }

    @FromConfig(value = "take", fallbackName = "take", description = "Take experience away, holding at zero")
    @Permission("uxmlevels.admin.take")
    public void take(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("track") @SuggestUsing(TrackSuggestions.KEY) String trackId,
            @Arg(value = "amount", min = 1) long amount) {
        run(
                sender,
                name,
                trackId,
                (who, target, track) -> report(
                        who, target, name, track, trackId, adjustments.take(target, track.id(), amount), Keys.TOOK));
    }

    @FromConfig(
            value = "reset",
            fallbackName = "reset",
            description = "Start a player again and take them off every board")
    @Permission("uxmlevels.admin.reset")
    public void reset(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name) {
        CommandSender who = sender.bukkit();
        Optional<UUID> target = Targets.idOf(server, name);
        if (target.isEmpty()) {
            messages.send(who, Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        UUID owner = target.get();
        scheduler.async(() -> {
            try {
                reset.reset(owner);
            } catch (RuntimeException refused) {
                messages.send(who, Keys.STORAGE_FAILED);
                throw refused;
            }
            messages.send(who, Keys.PLAYER_RESET, Text.placeholder("player", name));
        });
    }

    @FromConfig(value = "set", fallbackName = "set", description = "Move a player to exactly one level")
    @Permission("uxmlevels.admin.set")
    public void set(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("track") @SuggestUsing(TrackSuggestions.KEY) String trackId,
            @Arg(value = "level", min = 1) int level) {
        run(
                sender,
                name,
                trackId,
                (who, target, track) -> report(
                        who,
                        target,
                        name,
                        track,
                        trackId,
                        adjustments.setLevel(target, track.id(), level),
                        Keys.LEVEL_SET));
    }

    @FromConfig(value = "boost", fallbackName = "boost", description = "Start a temporary multiplier")
    @Permission("uxmlevels.admin.boost")
    public void boost(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg(value = "multiplier", min = 0.01d) double multiplier,
            @Arg("duration") String duration) {
        CommandSender who = sender.bukkit();
        Optional<UUID> target = Targets.idOf(server, name);
        if (target.isEmpty()) {
            messages.send(who, Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        Optional<Duration> length = parse(duration);
        if (length.isEmpty()) {
            messages.send(who, Keys.BAD_DURATION, Text.placeholder("duration", duration));
            return;
        }
        if (!Double.isFinite(multiplier) || multiplier <= 0.0d) {
            messages.send(who, Keys.BAD_MULTIPLIER);
            return;
        }
        scheduler.async(() -> {
            boosts.start(target.get(), multiplier, length.get());
            messages.send(
                    who,
                    Keys.BOOST_STARTED,
                    Text.placeholder("player", name),
                    Text.placeholder("multiplier", TrackText.decimal(multiplier)),
                    Text.placeholder("duration", duration));
        });
    }

    @FromConfig(
            value = "unboost",
            fallbackName = "unboost",
            description = "Stop whatever temporary multiplier a player carries")
    @Permission("uxmlevels.admin.boost")
    public void unboost(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name) {
        CommandSender who = sender.bukkit();
        Optional<UUID> target = Targets.idOf(server, name);
        if (target.isEmpty()) {
            messages.send(who, Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        scheduler.async(() -> {
            Keys result =
                    switch (boosts.stop(target.get())) {
                        case GrantBoost.Outcome.Stopped ignored -> Keys.BOOST_STOPPED;
                        case GrantBoost.Outcome.NothingRunning ignored -> Keys.BOOST_NOTHING_RUNNING;
                        case GrantBoost.Outcome.Started ignored -> Keys.BOOST_STOPPED;
                    };
            messages.send(who, result, Text.placeholder("player", name));
        });
    }

    @FunctionalInterface
    private interface Work {
        void run(CommandSender who, UUID target, Track track);
    }

    private void tellLevelUp(UUID player, Track track, LevelChange change) {
        if (!change.isLevelUp()) {
            return;
        }
        Player online = server.getPlayer(player);
        if (online == null) {
            return;
        }
        scheduler.entity(
                online,
                () -> messages.send(
                        online,
                        Keys.LEVEL_UP,
                        Text.component("track", TrackText.nameOf(track, online)),
                        Text.placeholder("amount", Numbers.grouped(Math.abs(change.delta()))),
                        Text.placeholder("level", String.valueOf(change.levelAfter()))));
    }

    private void run(Sender sender, String name, String trackId, Work work) {
        CommandSender who = sender.bukkit();
        Optional<Track> track = rules.current().track(TrackId.of(trackId));
        if (track.isEmpty()) {
            messages.send(who, Keys.UNKNOWN_TRACK, Text.placeholder("track", trackId));
            return;
        }
        Optional<UUID> target = Targets.idOf(server, name);
        if (target.isEmpty()) {
            messages.send(who, Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        Track subject = track.get();
        UUID owner = target.get();
        scheduler.async(() -> {
            try {
                work.run(who, owner, subject);
            } catch (RuntimeException refused) {
                messages.send(who, Keys.STORAGE_FAILED);
                throw refused;
            }
        });
    }

    private void report(
            CommandSender who,
            UUID target,
            String name,
            Track track,
            String trackId,
            AdjustExperience.Outcome outcome,
            Keys success) {
        switch (outcome) {
            case AdjustExperience.Outcome.Adjusted adjusted -> {
                messages.send(
                        who,
                        success,
                        Text.placeholder("player", name),
                        Text.component("track", TrackText.nameOf(track, who)),
                        Text.placeholder(
                                "amount",
                                Numbers.grouped(Math.abs(adjusted.change().delta()))),
                        Text.placeholder(
                                "level", String.valueOf(adjusted.change().levelAfter())));
                tellLevelUp(target, track, adjusted.change());
            }
            case AdjustExperience.Outcome.LevelOutOfRange range ->
                messages.send(
                        who, Keys.LEVEL_OUT_OF_RANGE, Text.placeholder("maximum", String.valueOf(range.maximum())));
            case AdjustExperience.Outcome.UnknownTrack ignored ->
                messages.send(who, Keys.UNKNOWN_TRACK, Text.placeholder("track", trackId));
        }
    }

    private static TagResolver[] moved(String name, Track track, long amount, Audience who) {
        return new TagResolver[] {
            Text.placeholder("player", name),
            Text.component("track", TrackText.nameOf(track, who)),
            Text.placeholder("amount", Numbers.grouped(amount)),
        };
    }

    private static Optional<Duration> parse(String written) {
        return Durations.tryParse(written).filter(parsed -> !parsed.isZero() && !parsed.isNegative());
    }

    @FromConfig(
            value = "doctor",
            fallbackName = "doctor",
            description = "Say how this plugin is, in one line per thing that can be wrong")
    @Permission("uxmlevels.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.placeholder("check", entry.name()),
                    Text.placeholder("said", entry.result().message()));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }
}
