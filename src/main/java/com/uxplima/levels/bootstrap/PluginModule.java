package com.uxplima.levels.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.adapter.ValueNames;
import com.uxplima.levels.adapter.inbound.command.AdminCommand;
import com.uxplima.levels.adapter.inbound.command.BoardSuggestions;
import com.uxplima.levels.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.levels.adapter.inbound.command.LevelsCommand;
import com.uxplima.levels.adapter.inbound.command.PlayerSuggestions;
import com.uxplima.levels.adapter.inbound.command.TrackSuggestions;
import com.uxplima.levels.adapter.inbound.gui.LeaderboardMenu;
import com.uxplima.levels.adapter.inbound.gui.MainMenu;
import com.uxplima.levels.adapter.inbound.gui.MenuWords;
import com.uxplima.levels.adapter.inbound.gui.PrestigeMenu;
import com.uxplima.levels.adapter.inbound.gui.RewardsMenu;
import com.uxplima.levels.adapter.inbound.gui.Windows;
import com.uxplima.levels.adapter.inbound.listener.ActivityLog;
import com.uxplima.levels.adapter.inbound.listener.BlockMarkListener;
import com.uxplima.levels.adapter.inbound.listener.EarningReports;
import com.uxplima.levels.adapter.inbound.listener.ExperienceListener;
import com.uxplima.levels.adapter.inbound.listener.LanguageListener;
import com.uxplima.levels.adapter.inbound.listener.PlaytimeTicker;
import com.uxplima.levels.adapter.inbound.listener.SessionListener;
import com.uxplima.levels.adapter.outbound.ActionListRewards;
import com.uxplima.levels.adapter.outbound.AllTimeBoard;
import com.uxplima.levels.adapter.outbound.BoardPlaceholders;
import com.uxplima.levels.adapter.outbound.BukkitPermissionMultipliers;
import com.uxplima.levels.adapter.outbound.CachedLeaderboard;
import com.uxplima.levels.adapter.outbound.ChunkPlacedBlocks;
import com.uxplima.levels.adapter.outbound.LevelsBoardText;
import com.uxplima.levels.adapter.outbound.LevelsPlaceholders;
import com.uxplima.levels.adapter.outbound.PluginHealth;
import com.uxplima.levels.adapter.outbound.PluginSettings;
import com.uxplima.levels.adapter.outbound.ProgressHud;
import com.uxplima.levels.adapter.outbound.RuleFiles;
import com.uxplima.levels.adapter.outbound.SqlBoostStore;
import com.uxplima.levels.adapter.outbound.SqlProgressRepository;
import com.uxplima.levels.adapter.outbound.SqlRewardLedger;
import com.uxplima.levels.adapter.outbound.WalletEconomy;
import com.uxplima.levels.adapter.outbound.economy.LevelsWallet;
import com.uxplima.levels.adapter.outbound.economy.ServerCurrencies;
import com.uxplima.levels.application.AdjustExperience;
import com.uxplima.levels.application.AwardForEvent;
import com.uxplima.levels.application.ClaimReward;
import com.uxplima.levels.application.ExperienceBoards;
import com.uxplima.levels.application.GrantBoost;
import com.uxplima.levels.application.GrantExperience;
import com.uxplima.levels.application.ResetPlayer;
import com.uxplima.levels.application.RunPrestige;
import com.uxplima.levels.application.TrackBoards;
import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.levels.application.port.Economy;
import com.uxplima.levels.application.port.PlacedBlocks;
import com.uxplima.levels.domain.EarningWindow;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardPresence;
import com.uxplima.uxmlib.board.BoardRecorder;
import com.uxplima.uxmlib.board.SqlBoardStore;
import com.uxplima.uxmlib.board.Standings;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandLine;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.KeyedCooldowns;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.config.ClasspathFiles;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.hud.ActionBarManager;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.migration.MigrationResources;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String THEME_FOLDER = "uxmTheme";

    private boolean placeholdersPublished;

    private static final String MESSAGES = "messages";

    private static final String MIGRATIONS = "db/migration";

    private static final String MENUS = "menus";

    private record Window(String id, int rows) {}

    private static final List<Window> WINDOWS = List.of(
            new Window(MainMenu.MENU, MainMenu.ROWS),
            new Window(RewardsMenu.MENU, RewardsMenu.ROWS),
            new Window(PrestigeMenu.MENU, PrestigeMenu.ROWS),
            new Window(LeaderboardMenu.MENU, LeaderboardMenu.ROWS));

    private static final String[] SHIPPED_TRACKS = {"global", "mining", "combat"};
    private static final String[] SHIPPED_EVENTS = {"general", "mining", "combat"};

    private static final long HOUR_MILLIS = 3_600_000L;

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Database database;
    private com.uxplima.uxmlib.storage.sql.@org.jspecify.annotations.Nullable StorageSettings storageOpened;

    private @Nullable DataSynchronizer sync;

    private com.uxplima.uxmlib.board.@Nullable Leaderboard periodBoards;

    private @Nullable Standings boardStandings;

    private @Nullable TrackBoards trackBoards;

    private com.uxplima.uxmlib.scheduler.@Nullable TaskHandle boardTask;

    private @Nullable Runnable unpublish;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable LanguageResolver resolver;

    private @Nullable Languages languages;

    private com.uxplima.uxmlib.scheduler.@Nullable TaskHandle saveTask;

    private static final java.time.Duration SAVE_PERIOD = java.time.Duration.ofMinutes(5L);

    private @Nullable CachedLeaderboard leaderboard;
    private @Nullable ProgressHud hud;
    private @Nullable PlaytimeTicker playtime;
    private @Nullable MenuListener menuClicks;
    private @Nullable Windows windows;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(
                dataFolder.resolve("config.conf"),
                dataFolder,
                new RuleFiles(styler(), plugin.getSLF4JLogger()),
                styler());
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Path dataFolder = plugin.getDataFolder().toPath();
        Scheduler scheduler = new PaperScheduler(plugin);
        this.languages = readLanguages();
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver languageResolver =
                new LanguageResolver(() -> settings.snapshot().language(), chosen, LanguageServices::registered);
        this.resolver = languageResolver;
        LanguageChoices languageChoices = new LanguageChoices(
                this::foundLocales, languageResolver, settings.snapshot().language());

        Messages messages = buildMessages(languageResolver);
        this.messages = messages;
        TrackText.readWordsWith(messages::expandLine);
        settings.afterReload(this::reloadMessages);

        Database openDatabase = openDatabase();
        this.database = openDatabase;
        DataSynchronizer sync = DataSynchronizers.forStore(
                settings.snapshot().storage(),
                openDatabase,
                scheduler,
                settings.snapshot().syncEvery());
        this.sync = sync;
        PluginSettings.Snapshot snapshot = settings.snapshot();

        SqlProgressRepository repository = new SqlProgressRepository(
                openDatabase,
                settings.snapshot().storage().table("name"),
                settings.snapshot().storage().table("progress"),
                plugin.getSLF4JLogger(),
                sync);
        SqlRewardLedger ledger =
                new SqlRewardLedger(openDatabase, settings.snapshot().storage().table("claim"));
        SqlBoostStore boosts = new SqlBoostStore(
                openDatabase, settings.snapshot().storage().table("boost"), plugin.getSLF4JLogger(), sync);
        BukkitPermissionMultipliers permissions = new BukkitPermissionMultipliers(plugin.getServer(), settings);
        LevelsWallet wallet = new LevelsWallet(ServerCurrencies.of(
                plugin.getName(), settings.snapshot().economy().treasuryWait(), System.getLogger(plugin.getName())));
        wallet.problemWith(settings.snapshot().economy().currency())
                .ifPresent(problem -> plugin.getSLF4JLogger()
                        .warn(
                                "economy.currency {} A prestige that costs money will refuse everybody until"
                                        + " it is changed or that plugin is installed.",
                                problem));
        ActionListRewards actions = new ActionListRewards(plugin.getServer(), scheduler, wallet, messages, styler());
        Economy economy = new WalletEconomy(
                plugin.getServer(),
                scheduler,
                wallet,
                () -> settings.snapshot().economy().currency(),
                plugin.getSLF4JLogger());

        CachedLeaderboard cachedLeaderboard = new CachedLeaderboard(
                openDatabase,
                settings.snapshot().storage().table("name"),
                settings.snapshot().storage().table("progress"),
                settings,
                scheduler,
                plugin.getSLF4JLogger(),
                snapshot.leaderboard().size(),
                snapshot.leaderboard().refresh());
        this.leaderboard = cachedLeaderboard;
        java.time.Clock boardClock = Clock.systemUTC();
        SqlBoardStore boardRepository = new SqlBoardStore(
                openDatabase,
                settings.snapshot().storage().table("board"),
                settings.snapshot().storage().table("name"),
                plugin.getLogger());
        TrackBoards tracks = new TrackBoards(settings, track -> new AllTimeBoard(cachedLeaderboard, track));
        this.trackBoards = tracks;
        com.uxplima.uxmlib.board.Leaderboard periods = new com.uxplima.uxmlib.board.Leaderboard(
                boardRepository,
                tracks::boards,
                this::nameOf,
                () -> settings.snapshot().leaderboard().shared(),
                boardClock);
        this.periodBoards = periods;
        Standings standings = new Standings(boardRepository, periods);
        this.boardStandings = standings;
        BoardRecorder recorder = new BoardRecorder(boardRepository, periods, standings, scheduler::async, boardClock);
        ExperienceBoards experienceBoards = new ExperienceBoards(tracks, recorder::add, player -> {
            boardRepository.erase(player);
            if (standings.loaded(player)) {
                standings.load(player);
            }
            periods.refresh();
        });
        BoardPresence presence = new BoardPresence(standings, boardRepository);
        plugin.getServer().getPluginManager().registerEvents(presence, plugin);
        presence.loadOnline(plugin.getServer().getOnlinePlayers(), scheduler::async);
        this.boardTask = scheduler.asyncTimer(
                java.time.Duration.ZERO, snapshot.leaderboard().refresh(), handle -> periods.refresh());

        EarningWindow window = new EarningWindow(HOUR_MILLIS);
        KeyedCooldowns<String> cooldowns = KeyedCooldowns.create();

        GrantExperience grants = new GrantExperience(
                settings,
                repository,
                ledger,
                boosts,
                permissions,
                actions,
                window,
                Clock.systemUTC(),
                experienceBoards);
        AdjustExperience adjustments = new AdjustExperience(settings, repository);
        ViewProgress views = new ViewProgress(settings, repository, grants, cachedLeaderboard);
        ClaimReward claims = new ClaimReward(settings, repository, ledger, actions);
        RunPrestige prestige = new RunPrestige(settings, repository, ledger, economy);
        GrantBoost boostGrants = new GrantBoost(boosts, Clock.systemUTC());
        AwardForEvent awards = new AwardForEvent(
                settings,
                grants,
                permissions,
                cooldowns,
                () -> ThreadLocalRandom.current().nextDouble());

        ProgressHud progressHud = new ProgressHud(
                plugin.getServer(),
                scheduler,
                settings,
                views,
                messages,
                new BossBarManager(scheduler, plugin.getServer()),
                new ActionBarManager(scheduler, plugin.getServer()),
                snapshot.hud().refresh(),
                snapshot.hud().gainNotice());
        this.hud = progressHud;

        ChunkPlacedBlocks placedBlocks = new ChunkPlacedBlocks(
                plugin.getServer(),
                new NamespacedKey(plugin, "placed"),
                snapshot.antiAbuse().marksPerChunk());
        EarningReports reports = new EarningReports(plugin.getServer(), settings, messages, progressHud);
        ActivityLog activity = new ActivityLog();

        PlaytimeTicker ticker = new PlaytimeTicker(plugin.getServer(), scheduler, settings, awards, reports, activity);
        this.playtime = ticker;
        ticker.start();

        MainMenu menu = buildMenus(scheduler, messages, views, ledger, claims, prestige);

        registerListeners(
                repository,
                boosts,
                placedBlocks,
                snapshot,
                reports,
                awards,
                activity,
                permissions,
                cooldowns,
                progressHud,
                scheduler);
        registerCommands(
                dataFolder,
                scheduler,
                messages,
                views,
                repository,
                cachedLeaderboard,
                prestige,
                menu,
                grants,
                adjustments,
                boostGrants,
                languageChoices,
                new ResetPlayer(settings, repository, ledger, experienceBoards));
        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(languageResolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());
        registerPlaceholders(views);
        startPainting(progressHud, permissions, activity);
    }

    private MainMenu buildMenus(
            Scheduler scheduler,
            Messages messages,
            ViewProgress views,
            SqlRewardLedger ledger,
            ClaimReward claims,
            RunPrestige prestige) {
        MenuBindings bindings = new MenuBindings();
        MenuRenderer renderer = new MenuRenderer(
                new ItemRenderer(new MenuWords(messages, styler()), () -> styler().theme(), bindings.placeholders()),
                bindings.conditions());
        Menus engine = Menus.builder(renderer, scheduler, bindings.lists())
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .build();
        MenuBasics.register(bindings, engine);
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        renderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;

        Windows opened = new Windows(engine, messages, plugin.getDataFolder().toPath(), Log.of(plugin.getLogger()));
        this.windows = opened;
        RewardsMenu rewards = new RewardsMenu(bindings, opened, settings, views, ledger, claims, scheduler, messages);
        LeaderboardMenu top = new LeaderboardMenu(
                bindings,
                opened,
                Objects.requireNonNull(leaderboard),
                settings.snapshot().leaderboard().size());
        new PrestigeMenu(bindings, opened, settings, prestige, scheduler, messages);
        MainMenu main = new MainMenu(bindings, opened, views, rewards, top);
        readWindows();
        for (String unanswered : bindings.validate(opened.specs())) {
            plugin.getSLF4JLogger().warn("A window of this plugin names '{}', and nothing answers it.", unanswered);
        }
        return main;
    }

    private void readWindows() {
        Windows opened = windows;
        if (opened == null) {
            return;
        }
        for (Window window : WINDOWS) {
            opened.read(window.id(), window.rows());
        }
    }

    private void registerListeners(
            SqlProgressRepository repository,
            SqlBoostStore boosts,
            ChunkPlacedBlocks placedBlocks,
            PluginSettings.Snapshot snapshot,
            EarningReports reports,
            AwardForEvent awards,
            ActivityLog activity,
            BukkitPermissionMultipliers permissions,
            KeyedCooldowns<String> cooldowns,
            ProgressHud progressHud,
            Scheduler scheduler) {
        var manager = plugin.getServer().getPluginManager();
        manager.registerEvents(repository, plugin);
        manager.registerEvents(boosts, plugin);
        manager.registerEvents(activity, plugin);
        manager.registerEvents(new SessionListener(progressHud, permissions, cooldowns, activity, reports), plugin);
        manager.registerEvents(
                new ExperienceListener(awards, reports, placedBlocks(placedBlocks, snapshot), scheduler), plugin);
        if (snapshot.antiAbuse().markPlayerPlacedBlocks()) {
            manager.registerEvents(placedBlocks, plugin);
            manager.registerEvents(new BlockMarkListener(placedBlocks), plugin);
        }
    }

    private static PlacedBlocks placedBlocks(ChunkPlacedBlocks real, PluginSettings.Snapshot snapshot) {
        if (snapshot.antiAbuse().markPlayerPlacedBlocks()) {
            return real;
        }
        return new PlacedBlocks() {

            @Override
            public boolean isPlayerPlaced(com.uxplima.levels.domain.BlockRef block) {
                return false;
            }

            @Override
            public void remember(com.uxplima.levels.domain.BlockRef block) {}

            @Override
            public void forget(com.uxplima.levels.domain.BlockRef block) {}
        };
    }

    private void startPainting(ProgressHud progressHud, BukkitPermissionMultipliers permissions, ActivityLog activity) {
        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            permissions.refresh(player.getUniqueId());
            activity.seen(player.getUniqueId());
            progressHud.start(player);
        }
    }

    private void registerPlaceholders(ViewProgress views) {
        this.unpublish = PlaceholderExpansions.registered(
                        LevelsPlaceholders.IDENTIFIER,
                        new PlaceholderRegistry()
                                .fallback(new LevelsPlaceholders(
                                        views,
                                        new BoardPlaceholders(
                                                boardAnswers(),
                                                Objects.requireNonNull(periodBoards, "periodBoards"),
                                                views))),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
        this.placeholdersPublished = unpublish != null;
    }

    private void registerCommands(
            Path dataFolder,
            Scheduler scheduler,
            Messages messages,
            ViewProgress views,
            SqlProgressRepository repository,
            CachedLeaderboard cachedLeaderboard,
            RunPrestige prestige,
            MainMenu menu,
            GrantExperience grants,
            AdjustExperience adjustments,
            GrantBoost boostGrants,
            LanguageChoices languageChoices,
            ResetPlayer reset) {
        ConfiguredCommands commands = ConfiguredCommands.load(dataFolder.resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(languageChoices))
                .suggestions(TrackSuggestions.KEY, new TrackSuggestions(settings))
                .suggestions(PlayerSuggestions.KEY, new PlayerSuggestions(plugin.getServer()))
                .suggestions(
                        BoardSuggestions.PERIOD,
                        new BoardSuggestions(() -> settings.snapshot().leaderboard().periods().stream()
                                .sorted()
                                .map(BoardPeriod::word)
                                .toList()));

        if (commands.isEnabled(LevelsCommand.KEY, "levels")) {
            AnnotatedCommands.register(
                    plugin,
                    new LevelsCommand(
                            settings,
                            views,
                            repository,
                            cachedLeaderboard,
                            Objects.requireNonNull(periodBoards, "periodBoards"),
                            () -> settings.snapshot().leaderboard().chatLines(),
                            prestige,
                            menu,
                            messages,
                            scheduler,
                            plugin.getServer(),
                            languageChoices,
                            () -> settings.snapshot().language()),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmlevels")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            this::reload,
                            settings,
                            grants,
                            adjustments,
                            boostGrants,
                            messages,
                            scheduler,
                            plugin.getServer(),
                            plugin.getPluginMeta().getVersion(),
                            this::healthChecks,
                            reset),
                    resolvers,
                    scheduler);
        }
    }

    void reload() {
        settings.reload();
        PluginSettings.Snapshot snapshot = settings.snapshot();
        if (hud != null) {
            hud.reconfigure(snapshot.hud().refresh(), snapshot.hud().gainNotice());
        }
        if (playtime != null) {
            playtime.reconfigure();
        }
        readWindows();
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        Database opened = this.database;
        com.uxplima.uxmlib.storage.sql.StorageSettings openedWith = this.storageOpened;
        Windows open = this.windows;
        return java.util.List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.ping(),
                        () -> opened == null || openedWith == null ? "not open" : openedWith.describe(opened)),
                PluginHealth.windows(() -> open == null ? 0 : open.specs().size()),
                PluginHealth.placeholders(() -> placeholdersPublished));
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    private BoardAnswers boardAnswers() {
        LevelsBoardText text = new LevelsBoardText(
                (key, reader, values) ->
                        wordFor(key, reader == null ? null : plugin.getServer().getOfflinePlayer(reader), values),
                Objects.requireNonNull(trackBoards, "trackBoards"));
        return new BoardAnswers(
                Objects.requireNonNull(periodBoards, "periodBoards"),
                Objects.requireNonNull(boardStandings, "boardStandings"),
                text,
                () -> settings.snapshot().leaderboard().emptyHead());
    }

    private String nameOf(java.util.UUID player) {
        String name = plugin.getServer().getOfflinePlayer(player).getName();
        return name == null ? player.toString() : name;
    }

    private String wordFor(Keys key, org.bukkit.@Nullable OfflinePlayer viewer, java.util.Map<String, String> values) {
        org.bukkit.entity.Player online = viewer == null ? null : viewer.getPlayer();
        net.kyori.adventure.audience.Audience reader =
                online == null ? net.kyori.adventure.audience.Audience.empty() : online;
        net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[] filled = values.entrySet().stream()
                .map(entry -> com.uxplima.uxmlib.text.Text.placeholder(entry.getKey(), entry.getValue()))
                .toArray(net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[]::new);
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(Objects.requireNonNull(messages, "messages").render(reader, key, filled));
    }

    void shutdown() {
        Operands.forgetEverything();
        takeThePlaceholdersDown();
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        saveChoices();
        if (menuClicks != null) {
            menuClicks.uninstall();
        }
        if (playtime != null) {
            playtime.close();
        }
        if (hud != null) {
            hud.close();
        }
        if (boardTask != null) {
            boardTask.cancel();
            boardTask = null;
        }
        if (leaderboard != null) {
            leaderboard.close();
        }
        if (sync != null) {
            sync.close();
            sync = null;
        }
        if (database != null) {
            database.close();
        }
    }

    private Database openDatabase() {
        StorageSettings storage = settings.snapshot().storage();
        Database opened = storage.open(plugin.getDataFolder().toPath(), plugin.getName());
        this.storageOpened = storage;
        Consumer<Database> migrate = into -> storage.migrate(
                into, MigrationResources.loadRequired(getClass().getClassLoader(), MIGRATIONS), "progress");
        StorageCopy.atStart(storage, plugin.getDataFolder().toPath(), migrate, opened);
        return opened;
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private Messages buildMessages(LocaleSource locales) {
        return new Messages(loadCatalog(), locales);
    }

    private Locale defaultLocale() {
        return settings.snapshot().language().defaultLocale();
    }

    private void reloadMessages() {
        if (messages == null) {
            return;
        }
        styler().reload(loadTheme());
        this.languages = readLanguages();
        reportLanguageProblems();
        LanguageResolver current = resolver;
        messages.reload(
                loadCatalog(),
                current == null ? LocaleSource.ofDefault(defaultLocale()) : current,
                Map.of(),
                TagResolver.empty());
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        Languages read = languages;
        if (read == null) {
            return;
        }
        for (String problem : read.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private MessageCatalog loadCatalog() {
        Languages read = languages;
        if (read == null) {
            read = readLanguages();
            this.languages = read;
        }
        return styler().style(read.catalog(), everyKey(), read.entries(), defaultLocale(), ValueNames::supplied);
    }

    private java.util.Set<Locale> foundLocales() {
        Languages read = languages;
        return read == null ? java.util.Set.of(defaultLocale()) : read.locales();
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private static List<MessageKey> everyKey() {
        List<MessageKey> keys = new ArrayList<>(List.of(Keys.values()));
        keys.addAll(List.of(CommandLine.values()));
        return keys;
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
        if (ShippedExamples.wanted(dataFolder.resolve("tracks"))) {
            for (String track : SHIPPED_TRACKS) {
                saveIfAbsent(dataFolder, "tracks/" + track + ".conf");
            }
        }
        if (ShippedExamples.wanted(dataFolder.resolve("events"))) {
            for (String group : SHIPPED_EVENTS) {
                saveIfAbsent(dataFolder, "events/" + group + ".conf");
            }
        }
        for (String window : ClasspathFiles.list(getClass().getClassLoader(), MENUS)) {
            saveIfAbsent(dataFolder, MENUS + "/" + window);
        }
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
