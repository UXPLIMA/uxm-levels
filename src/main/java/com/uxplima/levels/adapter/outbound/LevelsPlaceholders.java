package com.uxplima.levels.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import org.bukkit.OfflinePlayer;

import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import com.uxplima.uxmlib.text.Text;
import org.jspecify.annotations.Nullable;

public final class LevelsPlaceholders implements PlaceholderProvider {

    public static final String IDENTIFIER = "uxmlevels";

    private static final String NOTHING = "";

    private final ViewProgress views;
    private final BoardPlaceholders boards;

    public LevelsPlaceholders(ViewProgress views, BoardPlaceholders boards) {
        this.views = Objects.requireNonNull(views, "views");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String parameter) {
        String key = parameter.toLowerCase(Locale.ROOT);
        @Nullable String board = boards.answer(player, key);
        if (board != null || boards.isBoardKey(key)) {
            return board;
        }
        if (player == null) {
            return null;
        }
        int split = parameter.indexOf('_');
        if (split < 1 || split == parameter.length() - 1) {
            return null;
        }
        TrackId track;
        try {
            track = TrackId.of(parameter.substring(0, split));
        } catch (IllegalArgumentException notATrackId) {
            return null;
        }
        Optional<ViewProgress.View> view = views.of(player.getUniqueId(), track);
        if (view.isEmpty()) {
            return NOTHING;
        }
        return answer(view.get(), parameter.substring(split + 1).toLowerCase(Locale.ROOT));
    }

    private static @Nullable String answer(ViewProgress.View view, String what) {
        return switch (what) {
            case "level" -> String.valueOf(view.level());
            case "max_level" -> String.valueOf(view.maximumLevel());
            case "experience" -> String.valueOf(view.experience());
            case "experience_formatted" -> Numbers.grouped(view.experience());
            case "into" -> String.valueOf(view.into());
            case "next" -> String.valueOf(view.toNext());
            case "percent" -> String.valueOf(view.percent());
            case "prestige" -> String.valueOf(view.prestige());
            case "badge" -> Text.plain(Text.mini(view.badge()));
            case "badge_raw" -> view.badge();
            case "multiplier" -> TrackText.decimal(view.multiplier());
            case "position" -> positionOf(view);
            default -> null;
        };
    }

    private static String positionOf(ViewProgress.View view) {
        OptionalInt position = view.position();
        return position.isPresent() ? String.valueOf(position.getAsInt()) : NOTHING;
    }
}
