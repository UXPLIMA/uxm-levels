package com.uxplima.levels.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.levels.adapter.PrestigeReport;
import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.adapter.inbound.gui.MainMenu;
import com.uxplima.levels.application.RunPrestige;
import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.levels.application.port.Leaderboard;
import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = LevelsCommand.KEY, fallbackName = "levels", description = "See your levels and rewards")
public final class LevelsCommand {

    public static final String KEY = "levels";

    private static final String USE = "uxmlevels.use";
    private static final String OTHERS = "uxmlevels.others";
    private static final String PRESTIGE = "uxmlevels.prestige";

    private final RulesSource rules;
    private final ViewProgress views;
    private final ProgressRepository repository;
    private final com.uxplima.uxmlib.board.Leaderboard periods;
    private final IntSupplier chatLines;
    private final Leaderboard leaderboard;
    private final RunPrestige prestige;
    private final MainMenu menu;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Server server;
    private final LanguageChoices languageChoices;
    private final Supplier<LanguageSettings> languageSettings;

    public LevelsCommand(
            RulesSource rules,
            ViewProgress views,
            ProgressRepository repository,
            Leaderboard leaderboard,
            com.uxplima.uxmlib.board.Leaderboard periods,
            IntSupplier chatLines,
            RunPrestige prestige,
            MainMenu menu,
            Messages messages,
            Scheduler scheduler,
            Server server,
            LanguageChoices languageChoices,
            Supplier<LanguageSettings> languageSettings) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.views = Objects.requireNonNull(views, "views");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.periods = Objects.requireNonNull(periods, "periods");
        this.chatLines = Objects.requireNonNull(chatLines, "chatLines");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        this.prestige = Objects.requireNonNull(prestige, "prestige");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.languageChoices = Objects.requireNonNull(languageChoices, "languageChoices");
        this.languageSettings = Objects.requireNonNull(languageSettings, "languageSettings");
    }

    @Permission(USE)
    @Subcommand("")
    @PlayerOnly
    public void open(Sender sender) {
        Player player = player(sender);
        menu.open(player);
    }

    @Permission(USE)
    @FromConfig(value = "level", fallbackName = "level", description = "Say where the sender stands")
    @PlayerOnly
    public void level(
            Sender sender, @Arg(value = "track", optional = true) @SuggestUsing(TrackSuggestions.KEY) String trackId) {
        Player player = player(sender);
        List<ViewProgress.View> shown = trackId == null || trackId.isBlank()
                ? views.all(player.getUniqueId())
                : views.of(player.getUniqueId(), TrackId.of(trackId))
                        .map(List::of)
                        .orElseGet(List::of);

        if (shown.isEmpty()) {
            messages.send(player, unknownOrEmpty(trackId), Text.placeholder("track", String.valueOf(trackId)));
            return;
        }
        for (ViewProgress.View view : shown) {
            TagResolver[] tags = TrackText.tagsOf(view, player);
            messages.send(player, view.atMaximum() ? Keys.MAXIMUM_REACHED : Keys.OWN_LEVEL, tags);
        }
    }

    @Permission(OTHERS)
    @FromConfig(value = "level-of", fallbackName = "level of", description = "Say where another player stands")
    public void levelOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("track") @SuggestUsing(TrackSuggestions.KEY) String trackId) {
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
        scheduler.async(() -> {
            Progress held = repository.find(target.get(), subject.id());
            messages.send(
                    who,
                    Keys.OTHER_LEVEL,
                    Text.placeholder("player", name),
                    Text.component("track", TrackText.nameOf(subject, who)),
                    Text.placeholder("level", String.valueOf(held.levelOn(subject.curve()))),
                    Text.placeholder("maximum", String.valueOf(subject.curve().maximumLevel())));
        });
    }

    @Permission(USE)
    @FromConfig(value = "top", fallbackName = "top", description = "Print the best players on a track")
    public void top(
            Sender sender,
            @Arg("track") @SuggestUsing(TrackSuggestions.KEY) String trackId,
            @Arg(value = "period", optional = true, def = "alltime") @SuggestUsing(BoardSuggestions.PERIOD)
                    String period) {
        CommandSender who = sender.bukkit();
        Optional<Track> track = trackNamed(trackId);
        if (track.isEmpty()) {
            messages.send(who, Keys.UNKNOWN_TRACK, Text.placeholder("track", trackId));
            return;
        }
        Optional<BoardPeriod> when = BoardPeriod.byWord(period.toLowerCase(java.util.Locale.ROOT));
        if (when.isEmpty()) {
            messages.send(
                    who, Keys.TOP_UNKNOWN, Text.placeholder("track", trackId), Text.placeholder("period", period));
            return;
        }
        Track subject = track.get();
        if (when.get() != BoardPeriod.ALLTIME) {
            printPeriod(who, subject, when.get());
            return;
        }
        int lines = chatLines.getAsInt();
        List<Leaderboard.Standing> standings = leaderboard.top(subject.id(), lines);
        if (standings.isEmpty()) {
            messages.send(who, Keys.TOP_EMPTY, TrackText.tagsOf(subject, who));
            return;
        }
        messages.send(who, Keys.TOP_HEADER, TrackText.tagsOf(subject, who));
        for (Leaderboard.Standing standing : standings) {
            messages.send(
                    who,
                    Keys.TOP_LINE,
                    Text.placeholder("position", String.valueOf(standing.position())),
                    Text.placeholder("player", standing.name()),
                    Text.placeholder("level", String.valueOf(subject.curve().levelFor(standing.experience()))),
                    Text.placeholder("experience", Numbers.grouped(standing.experience())));
        }
        if (sender.isPlayer()
                && leaderboard
                        .positionOf(sender.player().orElseThrow().getUniqueId(), subject.id())
                        .isEmpty()) {
            messages.send(who, Keys.TOP_UNRANKED, Text.placeholder("limit", String.valueOf(lines)));
        }
    }

    private void printPeriod(CommandSender who, Track subject, BoardPeriod period) {
        Optional<com.uxplima.uxmlib.board.Board> board =
                periods.board(subject.id().value());
        List<com.uxplima.uxmlib.board.Leaderboard.Row> rows = IntStream.rangeClosed(1, chatLines.getAsInt())
                .mapToObj(place -> board.flatMap(found -> periods.at(found, period, place)))
                .flatMap(Optional::stream)
                .toList();
        if (rows.isEmpty()) {
            messages.send(who, Keys.TOP_EMPTY, TrackText.tagsOf(subject, who));
            return;
        }
        TagResolver[] track = TrackText.tagsOf(subject, who);
        TagResolver[] header = java.util.Arrays.copyOf(track, track.length + 1);
        header[track.length] = Text.component("period", messages.render(who, periodName(period)));
        messages.send(who, Keys.TOP_PERIOD_HEADER, header);
        for (int place = 0; place < rows.size(); place++) {
            com.uxplima.uxmlib.board.Leaderboard.Row row = rows.get(place);
            messages.send(
                    who,
                    Keys.TOP_PERIOD_LINE,
                    Text.placeholder("position", String.valueOf(place + 1)),
                    Text.placeholder("player", row.name()),
                    Text.placeholder("experience", Numbers.grouped(row.score())));
        }
    }

    private Optional<Track> trackNamed(String written) {
        try {
            return rules.current().track(TrackId.of(written));
        } catch (IllegalArgumentException notATrackId) {
            return Optional.empty();
        }
    }

    private static Keys periodName(BoardPeriod period) {
        return switch (period) {
            case ALLTIME -> Keys.PERIOD_ALLTIME;
            case MONTHLY -> Keys.PERIOD_MONTHLY;
            case WEEKLY -> Keys.PERIOD_WEEKLY;
            case DAILY -> Keys.PERIOD_DAILY;
        };
    }

    @Permission(PRESTIGE)
    @FromConfig(value = "prestige", fallbackName = "prestige", description = "Reset a finished track")
    @PlayerOnly
    public void prestige(Sender sender, @Arg("track") @SuggestUsing(TrackSuggestions.KEY) String trackId) {
        Player player = player(sender);
        Optional<Track> track = rules.current().track(TrackId.of(trackId));
        if (track.isEmpty()) {
            messages.send(player, Keys.UNKNOWN_TRACK, Text.placeholder("track", trackId));
            return;
        }
        Track subject = track.get();
        scheduler.async(() -> report(player, subject, prestige.run(player.getUniqueId(), subject.id())));
    }

    private void report(Player player, Track track, RunPrestige.Outcome outcome) {
        PrestigeReport.send(messages, player, track, outcome);
    }

    private Keys unknownOrEmpty(String trackId) {
        return trackId == null || trackId.isBlank() ? Keys.NO_TRACKS : Keys.UNKNOWN_TRACK;
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }

    @FromConfig(
            value = "lang",
            fallbackName = "lang",
            description = "Say what language this player reads, and what else this server has")
    @Permission("uxmlevels.language")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = languagePlayer(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", availableLanguages(player)));
    }

    @FromConfig(
            value = "lang-set",
            fallbackName = "lang set",
            description = "Read this plugin in one language, whatever the client is set to")
    @Permission("uxmlevels.language")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = languagePlayer(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = languageChoices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", availableLanguages(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        languageChoices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @FromConfig(
            value = "lang-reset",
            fallbackName = "lang reset",
            description = "Follow the client again, as a player who never chose anything does")
    @Permission("uxmlevels.language")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = languagePlayer(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        languageChoices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set the language another player reads")
    @Permission("uxmlevels.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer().set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear the language another player chose")
    @Permission("uxmlevels.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer().reset(sender.bukkit(), name);
    }

    private LanguageOfAnotherPlayer anotherPlayer() {
        return new LanguageOfAnotherPlayer(
                messages, languageChoices, () -> languageSettings.get().forcedLocale());
    }

    private Component availableLanguages(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                languageChoices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = languageSettings.get().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }

    private Player languagePlayer(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
