package com.uxplima.levels.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    CONTENT_TRACK_GLOBAL_NAME("track.global.name", "<accent>Global"),
    CONTENT_TRACK_MINING_NAME("track.mining.name", "<warn>Mining"),
    CONTENT_TRACK_COMBAT_NAME("track.combat.name", "<bad>Combat"),
    CONTENT_TRACK_GLOBAL_STARTER_NAME("track.global.starter.name", "<h:'Starter Kit':0>"),
    CONTENT_TRACK_GLOBAL_STARTER_LORE("track.global.starter.lore", "<subtext>A little help at the start."),
    CONTENT_TRACK_GLOBAL_SETTLED_NAME("track.global.settled.name", "<h:'Settled In':1>"),
    CONTENT_TRACK_GLOBAL_SETTLED_LORE("track.global.settled.lore", "<subtext>You have been here a while."),
    CONTENT_TRACK_GLOBAL_VETERAN_NAME("track.global.veteran.name", "<h:'Veteran':2>"),
    CONTENT_TRACK_GLOBAL_VETERAN_LORE("track.global.veteran.lore", "<subtext>Given the moment you reach it."),
    CONTENT_TRACK_MINING_EFFICIENT_NAME("track.mining.efficient.name", "<h:'Efficient':0>"),
    CONTENT_TRACK_MINING_EFFICIENT_LORE("track.mining.efficient.lore", "<subtext>A pickaxe that lasts."),
    CONTENT_TRACK_COMBAT_BLOODED_NAME("track.combat.blooded.name", "<h:'Blooded':0>"),
    CONTENT_TRACK_COMBAT_BLOODED_LORE("track.combat.blooded.lore", "<subtext>You have held your own."),
    LANGUAGE_CURRENT("language.current", "<tag:'LEVELS'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'LEVELS'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'LEVELS'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'LEVELS'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'LEVELS'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'LEVELS'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'LEVELS'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'LEVELS'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'LEVELS'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'LEVELS'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    USAGE("admin.usage", "<tag:'LEVELS'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'LEVELS'> <body>uxmLevels <value><version>"),
    RELOADED("admin.reloaded", "<tag:'LEVELS'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),
    GAVE(
            "admin.gave",
            "<tag:'LEVELS'> <body>You gave <value><amount><body> to <value><player><body> on <track><body>."),
    TOOK(
            "admin.took",
            "<tag:'LEVELS'> <body>You took <value><amount><body> from <value><player><body> on <track><body>."),
    LEVEL_SET(
            "admin.level-set",
            "<tag:'LEVELS'> <body><value><player><body> is now level <value><level><body> in <track><body>."),
    PLAYER_RESET(
            "admin.player-reset",
            "<tag:'LEVELS'> <body><value><player><body> starts every track again, and is off every board."),
    LEVEL_OUT_OF_RANGE(
            "admin.level-out-of-range", "<etag:'ERROR'> <body>That track stops at level <value><maximum><body>."),

    UNKNOWN_TRACK("error.unknown-track", "<etag:'ERROR'> <body>There is no track named <value><track><body>."),
    UNKNOWN_PLAYER(
            "error.unknown-player", "<etag:'ERROR'> <body>No player named <value><player><body> has ever joined."),
    UNKNOWN_REWARD("error.unknown-reward", "<etag:'ERROR'> <body>There is no reward named <value><reward><body>."),
    BAD_DURATION(
            "error.bad-duration",
            "<etag:'ERROR'> <body><value><duration><body> is not a length of time, such as 30m or 2h."),
    BAD_MULTIPLIER("error.bad-multiplier", "<etag:'ERROR'> <body>A multiplier is a number above zero."),
    STORAGE_FAILED("error.storage-failed", "<etag:'ERROR'> <body>The database refused that. Nothing changed."),

    GAIN_ACTION_BAR("levels.gain-action-bar", "<good>+<value><amount><subtext> <track>"),
    LEVEL_UP("levels.level-up", "<tag:'LEVELS'> <body>You are now level <value><level><body> in <track><body>."),
    HOURLY_CAP_REACHED(
            "levels.hourly-cap-reached", "<tag:'LEVELS'> <body>You have earned all you can on <track><body> for now."),
    OWN_LEVEL(
            "levels.own-level",
            "<tag:'LEVELS'> <track><body>: level <value><level><body> of <value><maximum><body>, <value><into><body> of <value><cost><body>."),
    OTHER_LEVEL(
            "levels.other-level",
            "<tag:'LEVELS'> <value><player><body> on <track><body>: level <value><level><body> of <value><maximum><body>."),
    MAXIMUM_REACHED("levels.maximum-reached", "<tag:'LEVELS'> <body>You have finished <track><body>."),
    NO_TRACKS("levels.no-tracks", "<tag:'LEVELS'> <body>This server has no track yet."),

    REWARD_CLAIMED("reward.claimed", "<tag:'LEVELS'> <body>You claimed <reward><body>."),
    REWARD_ALREADY_CLAIMED("reward.already-claimed", "<tag:'LEVELS'> <body>You already have <reward><body>."),
    REWARD_NOT_REACHED(
            "reward.not-reached",
            "<etag:'ERROR'> <body>That needs level <value><level><body>. You are <value><held><body>."),
    REWARD_NOT_CLAIMABLE("reward.not-claimable", "<tag:'LEVELS'> <body>That one is given to you on its own."),
    REWARD_GRANTED_AUTOMATICALLY("reward.granted-automatically", "<tag:'LEVELS'> <body>You were given <reward><body>."),

    PRESTIGE_DONE(
            "prestige.done",
            "<tag:'LEVELS'> <body>You prestiged <track><body> to <value><prestige><body>. Your multiplier is now <value><multiplier><body>."),
    PRESTIGE_LEVEL_TOO_LOW(
            "prestige.level-too-low",
            "<etag:'ERROR'> <body>Prestige needs level <value><level><body>. You are <value><held><body>."),
    PRESTIGE_MAXIMUM("prestige.maximum", "<tag:'LEVELS'> <body>You have prestiged this track as far as it goes."),
    PRESTIGE_NOT_ENOUGH_EXPERIENCE(
            "prestige.not-enough-experience",
            "<etag:'ERROR'> <body>Prestige needs <value><required><body> experience. You have <value><experience><body>."),
    PRESTIGE_NO_ECONOMY(
            "prestige.no-economy", "<etag:'ERROR'> <body>This prestige costs money and this server has no economy."),
    PRESTIGE_CANNOT_AFFORD(
            "prestige.cannot-afford", "<etag:'ERROR'> <body>Prestige costs <money><caps><cost></caps><body>."),

    BOOST_STARTED(
            "boost.started",
            "<tag:'LEVELS'> <body><value><player><body> now earns <value><multiplier><body> times, for <value><duration><body>."),
    BOOST_STOPPED("boost.stopped", "<tag:'LEVELS'> <body>The boost on <value><player><body> is stopped."),
    BOOST_NOTHING_RUNNING("boost.nothing-running", "<tag:'LEVELS'> <body><value><player><body> has no boost running."),

    TOP_HEADER("top.header", "<tag:'LEVELS'> <body>Top players on <track><body>"),
    TOP_LINE(
            "top.line",
            "<crumb><position><subtext> <value><player><subtext> level <value><level><subtext>, <value><experience>"),
    TOP_EMPTY("top.empty", "<tag:'LEVELS'> <body>Nobody has earned anything on <track><body> yet."),
    TOP_UNRANKED("top.unranked", "<tag:'LEVELS'> <body>You are not in the top <value><limit><body> yet."),
    TOP_UNKNOWN("top.unknown", "<etag:'ERROR'> <body>There is no board <value><track> <period><body>."),
    TOP_PERIOD_HEADER("top.period-header", "<tag:'LEVELS'> <body>Top players on <track><body>, <period>"),
    TOP_PERIOD_LINE(
            "top.period-line", "<crumb><position><subtext> <value><player><subtext> earned <value><experience>"),
    PERIOD_ALLTIME("period.alltime", "all time"),
    PERIOD_MONTHLY("period.monthly", "this month"),
    PERIOD_WEEKLY("period.weekly", "this week"),
    PERIOD_DAILY("period.daily", "today"),
    PLACEHOLDER_NOBODY("placeholder.nobody", "Nobody"),
    PLACEHOLDER_NONE("placeholder.none", "-"),
    PLACEHOLDER_RESETS_DAYS("placeholder.resets.days", "<days>d <hours>h"),
    PLACEHOLDER_RESETS_HOURS("placeholder.resets.hours", "<hours>h <minutes>m"),
    PLACEHOLDER_RESETS_MINUTES("placeholder.resets.minutes", "<minutes>m"),

    MENU_MISSING(
            "menu.missing", "<etag:'ERROR'> <body>This server has no <value><menu><body> window. Its file is gone."),
    MENU_LORE_DESCRIPTION("menu.lore.description", "Description"),
    MENU_LORE_DETAILS("menu.lore.details", "Details"),
    MENU_BUTTON_BACK("menu.button.back", "<accent>« Back"),
    MENU_BUTTON_PREVIOUS("menu.button.previous", "<accent>← Previous page"),
    MENU_BUTTON_NEXT("menu.button.next", "<accent>→ Next page"),
    MENU_BUTTON_PRESTIGE("menu.button.prestige", "<accent>Prestige"),

    MENU_MAIN_TITLE("menu.main.title", "Levels"),
    MENU_TRACK_TITLE("menu.track.title", "<track>"),
    MENU_TRACK_CRUMB("menu.track.crumb", "Track"),
    MENU_TRACK_DESCRIPTION(
            "menu.track.description", "One ladder you climb by playing.\nEvery track is climbed on its own."),
    MENU_TRACK_ACTION(
            "menu.track.action",
            "<cta>Click<subtext> to see the rewards\n<cta>Right click<subtext> to see the top players"),
    MENU_TRACK_LEVEL_LABEL("menu.track.level.label", "Level"),
    MENU_TRACK_LEVEL_VALUE("menu.track.level.value", "<value><level><subtext> of <value><maximum>"),
    MENU_TRACK_PROGRESS_LABEL("menu.track.progress.label", "Into this level"),
    MENU_TRACK_PROGRESS_VALUE(
            "menu.track.progress.value",
            "<value><into><subtext> of <value><cost><subtext>, <value><percent><subtext> per cent"),
    MENU_TRACK_MULTIPLIER_LABEL("menu.track.multiplier.label", "Multiplier"),
    MENU_TRACK_MULTIPLIER_VALUE("menu.track.multiplier.value", "<value><multiplier><subtext> times"),
    MENU_TRACK_PRESTIGE_LABEL("menu.track.prestige.label", "Prestige"),
    MENU_TRACK_PRESTIGE_VALUE("menu.track.prestige.value", "<value><prestige> <badge>"),

    MENU_REWARDS_TITLE("menu.rewards.title", "Rewards"),
    MENU_REWARD_TITLE("menu.reward.title", "<reward>"),
    MENU_REWARD_CRUMB("menu.reward.crumb", "Reward"),
    MENU_REWARD_DESCRIPTION("menu.reward.description", "<reward_description>"),
    MENU_REWARD_DEFAULT_DESCRIPTION("menu.reward.default-description", "What this track gives you at a level."),
    MENU_REWARD_ACTION("menu.reward.action", "<reward_action>"),
    MENU_REWARD_LEVEL_LABEL("menu.reward.level.label", "Needs level"),
    MENU_REWARD_LEVEL_VALUE("menu.reward.level.value", "<value><reward_level>"),
    MENU_REWARD_STATE_LABEL("menu.reward.state.label", "State"),
    MENU_REWARD_STATE_VALUE("menu.reward.state.value", "<reward_state>"),
    MENU_REWARD_STATE_CLAIMED("menu.reward.state-claimed", "<good>Claimed"),
    MENU_REWARD_STATE_READY("menu.reward.state-ready", "<cta>Ready"),
    MENU_REWARD_STATE_LOCKED("menu.reward.state-locked", "<bad>Not reached yet"),
    MENU_REWARD_STATE_AUTOMATIC("menu.reward.state-automatic", "<info>Given on its own"),
    MENU_REWARD_ACTION_CLAIM("menu.reward.action-claim", "<cta>Click<subtext> to claim it"),
    MENU_REWARD_ACTION_CLAIMED("menu.reward.action-claimed", "<subtext>You already have this one"),
    MENU_REWARD_ACTION_LOCKED("menu.reward.action-locked", "<subtext>Keep earning to reach it"),
    MENU_REWARD_ACTION_AUTOMATIC("menu.reward.action-automatic", "<subtext>It arrives the moment you reach the level"),

    MENU_PRESTIGE_TITLE("menu.prestige.title", "Prestige"),
    MENU_PRESTIGE_TILE_TITLE("menu.prestige.tile.title", "Prestige <track>"),
    MENU_PRESTIGE_TILE_CRUMB("menu.prestige.tile.crumb", "Reset"),
    MENU_PRESTIGE_TILE_DESCRIPTION(
            "menu.prestige.tile.description",
            "Start this track again from level one.\nYou keep a multiplier for every reset."),
    MENU_PRESTIGE_TILE_ACTION("menu.prestige.tile.action", "<cta>Click<subtext> to prestige this track"),
    MENU_PRESTIGE_HELD_LABEL("menu.prestige.tile.held.label", "Held"),
    MENU_PRESTIGE_HELD_VALUE(
            "menu.prestige.tile.held.value", "<value><prestige><subtext> of <value><prestige_maximum>"),
    MENU_PRESTIGE_LEVEL_LABEL("menu.prestige.tile.level.label", "Needs level"),
    MENU_PRESTIGE_LEVEL_VALUE(
            "menu.prestige.tile.level.value", "<value><prestige_level><subtext>, you are <value><level>"),
    MENU_PRESTIGE_EXPERIENCE_LABEL("menu.prestige.tile.experience.label", "Needs experience"),
    MENU_PRESTIGE_EXPERIENCE_VALUE(
            "menu.prestige.tile.experience.value",
            "<value><prestige_experience><subtext>, you have <value><experience>"),
    MENU_PRESTIGE_COST_LABEL("menu.prestige.tile.cost.label", "Costs"),
    MENU_PRESTIGE_COST_VALUE("menu.prestige.tile.cost.value", "<money><caps><prestige_cost></caps>"),
    MENU_PRESTIGE_REWARD_LABEL("menu.prestige.tile.reward.label", "Gives"),
    MENU_PRESTIGE_REWARD_VALUE(
            "menu.prestige.tile.reward.value", "<value><prestige_multiplier><subtext> times earnings"),

    MENU_TOP_TITLE("menu.top.title", "Top players"),
    MENU_TOP_TILE_TITLE("menu.top.tile.title", "<player>"),
    MENU_TOP_TILE_CRUMB("menu.top.tile.crumb", "Rank <position>"),
    MENU_TOP_TILE_DESCRIPTION(
            "menu.top.tile.description",
            "One of the players who are ahead on this track.\nThe order is the experience earned."),
    MENU_TOP_LEVEL_LABEL("menu.top.tile.level.label", "Level"),
    MENU_TOP_LEVEL_VALUE("menu.top.tile.level.value", "<value><top_level><subtext> of <value><maximum>"),
    MENU_TOP_EXPERIENCE_LABEL("menu.top.tile.experience.label", "Experience"),
    MENU_TOP_EXPERIENCE_VALUE("menu.top.tile.experience.value", "<value><top_experience>"),
    MENU_TOP_PRESTIGE_LABEL("menu.top.tile.prestige.label", "Prestige"),
    MENU_TOP_PRESTIGE_VALUE("menu.top.tile.prestige.value", "<value><top_prestige>"),
    MENU_TOP_EMPTY_TITLE("menu.top.empty.title", "Nobody yet"),
    MENU_TOP_EMPTY_CRUMB("menu.top.empty.crumb", "Top players"),
    MENU_TOP_EMPTY_DESCRIPTION(
            "menu.top.empty.description",
            "No player has earned anything here.\nThe first one to earn opens this list."),
    MENU_TOP_EMPTY_ACTION("menu.top.empty.action", "<subtext>Go and earn the first"),

    HUD_BOSS_BAR(
            "hud.boss-bar",
            "<track> <dim>|<subtext> level <value><level><subtext>, <value><percent><subtext> per cent"),
    HUD_ACTION_BAR(
            "hud.action-bar", "<track> <subtext>level <value><level> <dim>[<value><into><dim>/<value><cost><dim>]"),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'LEVELS'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so levels and experience are not saved"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works");
    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
