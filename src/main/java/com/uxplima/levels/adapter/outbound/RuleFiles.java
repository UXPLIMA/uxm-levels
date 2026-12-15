package com.uxplima.levels.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import com.uxplima.levels.domain.ClaimMode;
import com.uxplima.levels.domain.ExperienceAmount;
import com.uxplima.levels.domain.ExperienceEvent;
import com.uxplima.levels.domain.ExperienceTrigger;
import com.uxplima.levels.domain.HudSurfaces;
import com.uxplima.levels.domain.LevelCurve;
import com.uxplima.levels.domain.LevelsRules;
import com.uxplima.levels.domain.PermissionMultiplier;
import com.uxplima.levels.domain.PrestigeRule;
import com.uxplima.levels.domain.Reward;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class RuleFiles {

    private static final String TRACKS = "tracks";
    private static final String EVENTS = "events";
    private static final String SUFFIX = ".conf";

    private final Styler styler;
    private final Logger logger;

    public RuleFiles(Styler styler, Logger logger) {
        this.styler = Objects.requireNonNull(styler, "styler");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public LevelsRules read(
            Path dataFolder,
            Locale locale,
            PrestigeRule prestige,
            double globalMultiplier,
            List<PermissionMultiplier> permissionMultipliers,
            long hourlyCap) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(prestige, "prestige");

        Map<TrackId, Track> tracks = new LinkedHashMap<>();
        Map<TrackId, List<Reward>> rewards = new LinkedHashMap<>();
        HudClaims claims = new HudClaims();

        for (Path file : filesIn(dataFolder.resolve(TRACKS))) {
            TrackId id = TrackId.of(nameOf(file));
            HoconConfig config = HoconConfig.load(file);
            tracks.put(id, readTrack(id, config, claims, locale));
            rewards.put(id, readRewards(id, config, locale));
        }

        List<ExperienceEvent> events = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (Path file : filesIn(dataFolder.resolve(EVENTS))) {
            readEvents(file, seenIds, events);
        }
        events.removeIf(event -> {
            boolean orphan = !tracks.containsKey(event.track());
            if (orphan) {
                logger.warn(
                        "Event {} names track {}, which no file declares; it will never pay",
                        event.id(),
                        event.track());
            }
            return orphan;
        });

        return new LevelsRules(tracks, events, rewards, prestige, globalMultiplier, permissionMultipliers, hourlyCap);
    }

    private Track readTrack(TrackId id, HoconConfig config, HudClaims claims, Locale locale) {
        LevelCurve curve = LevelCurve.of(
                config.getInt("maximum-level", 100),
                config.getLong("base-cost", 100L),
                config.getDouble("growth", 1.15d));
        HudSurfaces asked = new HudSurfaces(
                config.getBoolean("hud.experience-bar", false),
                config.getBoolean("hud.boss-bar", false),
                config.getBoolean("hud.action-bar", false));
        return new Track(
                id,
                styler.apply(config.getString("display-name", id.value()), locale),
                config.getString("icon", "EXPERIENCE_BOTTLE"),
                curve,
                claims.grant(id, asked, logger));
    }

    private List<Reward> readRewards(TrackId track, HoconConfig config, Locale locale) {
        List<Reward> rewards = new ArrayList<>();
        for (String key : config.keys("rewards")) {
            String base = "rewards." + key + ".";
            rewards.add(new Reward(
                    key.toLowerCase(Locale.ROOT),
                    track,
                    config.getInt(base + "level", 1),
                    config.getString(base + "icon", "CHEST"),
                    styler.apply(config.getString(base + "name", key), locale),
                    styled(config.getList(base + "lore", String.class), locale),
                    config.getList(base + "actions", String.class),
                    claimModeOf(config.getString(base + "claim", "manual"), track, key)));
        }
        return List.copyOf(rewards);
    }

    private List<String> styled(List<String> lines, Locale locale) {
        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(styler.apply(line, locale));
        }
        return List.copyOf(out);
    }

    private static ClaimMode claimModeOf(String text, TrackId track, String reward) {
        return switch (text.trim().toLowerCase(Locale.ROOT)) {
            case "manual" -> ClaimMode.MANUAL;
            case "automatic", "auto" -> ClaimMode.AUTOMATIC;
            default ->
                throw new IllegalArgumentException(
                        "reward " + track + "/" + reward + " has claim = " + text + "; it must be manual or automatic");
        };
    }

    private void readEvents(Path file, Set<String> seenIds, List<ExperienceEvent> into) {
        HoconConfig config = HoconConfig.load(file);
        for (String key : config.keys("events")) {
            String id = key.toLowerCase(Locale.ROOT);
            if (!seenIds.add(id)) {
                throw new IllegalArgumentException(
                        "two event files declare an event named " + id + "; an event id must be unique");
            }
            String base = "events." + key + ".";
            into.add(new ExperienceEvent(
                    id,
                    TrackId.of(config.getString(base + "track", "global")),
                    triggerOf(config, base, id),
                    amountOf(config, base),
                    config.getDouble(base + "chance", 1.0d),
                    java.time.Duration.ofMillis(config.getLong(base + "cooldown-ms", 0L)),
                    config.getBoolean(base + "action-bar", true)));
        }
    }

    private static ExperienceTrigger triggerOf(HoconConfig config, String base, String id) {
        String type = config.getString(base + "type", "").trim().toLowerCase(Locale.ROOT);
        Set<String> filter = Set.copyOf(config.getList(base + "filter", String.class));
        return switch (type) {
            case "playtime" -> new ExperienceTrigger.Playtime();
            case "mining" -> new ExperienceTrigger.Mining(filter);
            case "combat" -> new ExperienceTrigger.Combat(filter);
            case "fishing" -> new ExperienceTrigger.Fishing(filter);
            case "eating" -> new ExperienceTrigger.Eating(filter);
            case "crafting" -> new ExperienceTrigger.Crafting(filter);
            case "chat" -> new ExperienceTrigger.Chat(config.getInt(base + "minimum-length", 0));
            default ->
                throw new IllegalArgumentException("event " + id + " has type = " + type
                        + "; it must be one of playtime, mining, combat, fishing, eating, crafting, chat");
        };
    }

    private static ExperienceAmount amountOf(HoconConfig config, String base) {
        long minimum = config.getLong(base + "minimum", -1L);
        long maximum = config.getLong(base + "maximum", -1L);
        if (minimum >= 0L || maximum >= 0L) {
            return new ExperienceAmount.Range(Math.max(0L, minimum), Math.max(Math.max(0L, minimum), maximum));
        }
        return new ExperienceAmount.Fixed(config.getLong(base + "amount", 1L));
    }

    private List<Path> filesIn(Path folder) {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.filter(path -> path.getFileName().toString().endsWith(SUFFIX))
                    .filter(Files::isRegularFile)
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            throw new IllegalStateException("cannot read the folder " + folder, unreadable);
        }
    }

    private static String nameOf(Path file) {
        String name = file.getFileName().toString();
        return name.substring(0, name.length() - SUFFIX.length());
    }

    private static final class HudClaims {

        private boolean experienceBar;
        private boolean bossBar;
        private boolean actionBar;

        private HudSurfaces grant(TrackId id, HudSurfaces asked, Logger logger) {
            boolean gotExperienceBar = take(asked.experienceBar(), experienceBar, id, "experience-bar", logger);
            experienceBar |= gotExperienceBar;
            boolean gotBossBar = take(asked.bossBar(), bossBar, id, "boss-bar", logger);
            bossBar |= gotBossBar;
            boolean gotActionBar = take(asked.actionBar(), actionBar, id, "action-bar", logger);
            actionBar |= gotActionBar;
            return new HudSurfaces(gotExperienceBar, gotBossBar, gotActionBar);
        }

        private static boolean take(boolean asked, boolean taken, TrackId id, String surface, Logger logger) {
            if (!asked) {
                return false;
            }
            if (taken) {
                logger.warn("Track {} asks for the {} but another track already has it; it is ignored", id, surface);
                return false;
            }
            return true;
        }
    }
}
