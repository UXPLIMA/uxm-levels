package com.uxplima.levels.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;

import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.LevelsRules;
import com.uxplima.levels.domain.PermissionMultiplier;
import com.uxplima.levels.domain.PrestigeRule;
import com.uxplima.uxmlib.board.BoardCalendar;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardSettings;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

public final class PluginSettings implements RulesSource {

    private static final String[] OPERATOR_LISTS = {"experience.permission-multipliers", "prestige.badges"};

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        HoconConfig config = HoconConfig.load(file);
        OptionalLong oldRefresh = takeMillisRefresh(config);
        boolean added = config.mergeDefaults("config.conf", resources, OPERATOR_LISTS);
        if (oldRefresh.isPresent()) {
            setRefreshSeconds(config, secondsOf(oldRefresh.getAsLong()));
            config.save();
            return true;
        }
        return added;
    }

    static OptionalLong takeMillisRefresh(HoconConfig config) {
        ConfigurationNode board = config.nodeAt("leaderboard");
        ConfigurationNode millis = board.node("refresh-ms");
        if (millis.virtual() || !board.node("refresh-seconds").virtual()) {
            return OptionalLong.empty();
        }
        long value = millis.getLong(120_000L);
        board.removeChild("refresh-ms");
        return OptionalLong.of(value);
    }

    static long secondsOf(long millis) {
        return Math.max(1L, (millis + 999L) / 1_000L);
    }

    private static void setRefreshSeconds(HoconConfig config, long seconds) {
        try {
            config.nodeAt("leaderboard", "refresh-seconds").set(seconds);
        } catch (SerializationException unwritable) {
            throw new IllegalStateException("cannot write leaderboard.refresh-seconds", unwritable);
        }
    }

    public record Experience(Duration playtimeInterval, Duration idleTimeout, long hourlyCap, double globalMultiplier) {

        public Experience {
            Objects.requireNonNull(playtimeInterval, "playtimeInterval");
            Objects.requireNonNull(idleTimeout, "idleTimeout");
            if (playtimeInterval.isZero() || playtimeInterval.isNegative()) {
                throw new IllegalArgumentException(
                        "experience.playtime-interval must be positive, got: " + playtimeInterval);
            }
            if (idleTimeout.isNegative()) {
                throw new IllegalArgumentException("experience.idle-timeout must not be negative");
            }
            if (hourlyCap < 0L) {
                throw new IllegalArgumentException("experience.hourly-cap must not be negative, got: " + hourlyCap);
            }
            if (!Double.isFinite(globalMultiplier) || globalMultiplier <= 0.0d) {
                throw new IllegalArgumentException(
                        "experience.global-multiplier must be above zero, got: " + globalMultiplier);
            }
        }
    }

    public record AntiAbuse(boolean markPlayerPlacedBlocks, int marksPerChunk) {

        public AntiAbuse {
            if (marksPerChunk < 1) {
                throw new IllegalArgumentException(
                        "anti-abuse.marks-per-chunk must be at least 1, got: " + marksPerChunk);
            }
        }
    }

    public record LeaderboardSettings(
            int size,
            Duration refresh,
            int chatLines,
            String emptyHead,
            Set<BoardPeriod> periods,
            ZoneId zone,
            DayOfWeek weekStart,
            int keepWindows) {

        public LeaderboardSettings {
            Objects.requireNonNull(refresh, "refresh");
            Objects.requireNonNull(emptyHead, "emptyHead");
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(weekStart, "weekStart");
            periods = Set.copyOf(Objects.requireNonNull(periods, "periods"));
            if (chatLines < 1) {
                throw new IllegalArgumentException("leaderboard.chat-lines must be at least 1, got: " + chatLines);
            }
            if (emptyHead.isBlank()) {
                throw new IllegalArgumentException("leaderboard.empty-head must name a head, got nothing");
            }
            if (keepWindows < 1) {
                throw new IllegalArgumentException("leaderboard.keep-windows must be at least 1, got: " + keepWindows);
            }
            if (size < 1) {
                throw new IllegalArgumentException("leaderboard.size must be at least 1, got: " + size);
            }
            if (refresh.isZero() || refresh.isNegative()) {
                throw new IllegalArgumentException("leaderboard.refresh must be positive, got: " + refresh);
            }
        }

        public BoardSettings shared() {
            return new BoardSettings(
                    size, refresh, periods, new BoardCalendar(zone, weekStart), keepWindows, emptyHead);
        }
    }

    public record Hud(Duration refresh, Duration gainNotice) {

        public Hud {
            Objects.requireNonNull(refresh, "refresh");
            Objects.requireNonNull(gainNotice, "gainNotice");
            if (refresh.isZero() || refresh.isNegative()) {
                throw new IllegalArgumentException("hud.refresh must be positive, got: " + refresh);
            }
            if (gainNotice.isZero() || gainNotice.isNegative()) {
                throw new IllegalArgumentException("hud.gain-notice must be positive, got: " + gainNotice);
            }
        }
    }

    public record Economy(String currency, java.time.Duration treasuryWait) {

        public Economy {
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(treasuryWait, "treasuryWait");
            if (currency.isBlank()) {
                throw new IllegalArgumentException("economy.currency names the balance a prestige costs");
            }
            if (treasuryWait.isZero() || treasuryWait.isNegative()) {
                throw new IllegalArgumentException("economy.treasury-wait-ms must be positive, got: " + treasuryWait);
            }
        }
    }

    public record Snapshot(
            LanguageSettings language,
            StorageSettings storage,
            Duration syncEvery,
            Economy economy,
            Experience experience,
            AntiAbuse antiAbuse,
            LeaderboardSettings leaderboard,
            Hud hud) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(storage, "storage");
            Objects.requireNonNull(syncEvery, "syncEvery");
            Objects.requireNonNull(economy, "economy");
            Objects.requireNonNull(experience, "experience");
            Objects.requireNonNull(antiAbuse, "antiAbuse");
            Objects.requireNonNull(leaderboard, "leaderboard");
            Objects.requireNonNull(hud, "hud");
        }
    }

    private final Path file;
    private final Path dataFolder;
    private final RuleFiles ruleFiles;
    private final Styler styler;

    private volatile Snapshot current;
    private volatile LevelsRules rules;

    public PluginSettings(Path file, Path dataFolder, RuleFiles ruleFiles, Styler styler) {
        this.file = Objects.requireNonNull(file, "file");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.ruleFiles = Objects.requireNonNull(ruleFiles, "ruleFiles");
        this.styler = Objects.requireNonNull(styler, "styler");
        HoconConfig config = HoconConfig.load(file);
        this.current = read(config);
        this.rules = readRules(config);
    }

    public Snapshot snapshot() {
        return current;
    }

    @Override
    public LevelsRules current() {
        return rules;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        HoconConfig config = HoconConfig.load(file);
        Snapshot readSnapshot = read(config);
        LevelsRules readRules = readRules(config);
        this.current = readSnapshot;
        this.rules = readRules;
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read(HoconConfig config) {
        return new Snapshot(
                language(config),
                readStorage(config),
                DataSynchronizers.every(config, "storage"),
                readEconomy(config),
                readExperience(config),
                readAntiAbuse(config),
                readLeaderboard(config),
                readHud(config));
    }

    private static Economy readEconomy(HoconConfig config) {
        return new Economy(
                config.getString("economy.currency", "exp"),
                java.time.Duration.ofMillis(config.getLong("economy.treasury-wait-ms", 250L)));
    }

    private LevelsRules readRules(HoconConfig config) {
        return ruleFiles.read(
                dataFolder,
                localeOf(config),
                readPrestige(config),
                config.getDouble("experience.global-multiplier", 1.0d),
                readPermissionMultipliers(config),
                config.getLong("experience.hourly-cap", 0L));
    }

    private static Locale localeOf(HoconConfig config) {
        return language(config).defaultLocale();
    }

    private static StorageSettings readStorage(HoconConfig config) {
        return StorageSettings.read(config, "storage", "levels.db", "uxmlevels_");
    }

    private Experience readExperience(HoconConfig config) {
        return new Experience(
                Duration.ofMillis(config.getLong("experience.playtime-interval-ms", 60_000L)),
                Duration.ofMillis(config.getLong("experience.idle-timeout-ms", 300_000L)),
                config.getLong("experience.hourly-cap", 0L),
                config.getDouble("experience.global-multiplier", 1.0d));
    }

    static List<PermissionMultiplier> readPermissionMultipliers(HoconConfig config) {
        List<PermissionMultiplier> multipliers = new ArrayList<>();
        for (String node : config.keys("experience.permission-multipliers")) {
            multipliers.add(new PermissionMultiplier(
                    node,
                    config.nodeAt("experience", "permission-multipliers", node).getDouble(1.0d)));
        }
        return List.copyOf(multipliers);
    }

    private AntiAbuse readAntiAbuse(HoconConfig config) {
        return new AntiAbuse(
                config.getBoolean("anti-abuse.mark-player-placed-blocks", true),
                config.getInt("anti-abuse.marks-per-chunk", 4096));
    }

    private LeaderboardSettings readLeaderboard(HoconConfig config) {
        return new LeaderboardSettings(
                config.getInt("leaderboard.size", 100),
                Duration.ofSeconds(config.getLong("leaderboard.refresh-seconds", 120L)),
                config.getInt("leaderboard.chat-lines", 10),
                config.getString("leaderboard.empty-head", "entity/player/wide/steve"),
                periods(config.getList("leaderboard.periods", String.class)),
                zone(config.getString("leaderboard.time-zone", "")),
                weekStart(config.getString("leaderboard.week-starts", "monday")),
                config.getInt("leaderboard.keep-windows", 12));
    }

    private static Set<BoardPeriod> periods(List<String> written) {
        if (written.isEmpty()) {
            return EnumSet.allOf(BoardPeriod.class);
        }
        Set<BoardPeriod> periods = EnumSet.noneOf(BoardPeriod.class);
        for (String word : written) {
            periods.add(BoardPeriod.byWord(word.toLowerCase(Locale.ROOT).strip())
                    .orElseThrow(() -> new IllegalArgumentException("leaderboard.periods names no period: " + word
                            + ". It takes alltime, monthly, weekly and daily")));
        }
        return periods;
    }

    private static ZoneId zone(String written) {
        if (written.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(written.strip());
        } catch (DateTimeException unknown) {
            throw new IllegalArgumentException(
                    "leaderboard.time-zone is not a time zone: " + written + ". Write one such as Europe/Istanbul",
                    unknown);
        }
    }

    private static DayOfWeek weekStart(String written) {
        try {
            return DayOfWeek.valueOf(written.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw new IllegalArgumentException(
                    "leaderboard.week-starts is not a day: " + written + ". Write one such as monday", unknown);
        }
    }

    private Hud readHud(HoconConfig config) {
        return new Hud(
                Duration.ofMillis(config.getLong("hud.refresh-ms", 1_000L)),
                Duration.ofMillis(config.getLong("hud.gain-notice-ms", 3_000L)));
    }

    private PrestigeRule readPrestige(HoconConfig config) {
        Map<Integer, String> badges = new LinkedHashMap<>();
        for (String key : config.keys("prestige.badges")) {
            try {
                badges.put(
                        Integer.parseInt(key),
                        styler.apply(config.getString("prestige.badges." + key, ""), localeOf(config)));
            } catch (NumberFormatException notANumber) {
                throw new IllegalArgumentException("prestige.badges keys are prestige counts, got: " + key, notANumber);
            }
        }
        return new PrestigeRule(
                config.getInt("prestige.required-level", 100),
                config.getDouble("prestige.money-cost", 0.0d),
                config.getLong("prestige.experience-cost", 0L),
                config.getInt("prestige.maximum", 10),
                config.getDouble("prestige.bonus-per-prestige", 0.1d),
                badges,
                styler.apply(config.getString("prestige.default-badge", ""), localeOf(config)));
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
