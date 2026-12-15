package com.uxplima.levels.adapter.inbound.gui;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmlib.gui.GuiText;
import com.uxplima.uxmlib.gui.style.MenuTiles;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;

public final class MenuWords implements GuiText {

    private static final Set<String> STYLED =
            Set.of("track", "badge", "prestige_badge", "reward", "reward_description", "reward_state", "reward_action");

    private final Messages messages;
    private final Styler styler;
    private final MenuTiles tiles;

    public MenuWords(Messages messages, Styler styler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.tiles = new MenuTiles(messages, styler);
    }

    @Override
    public Component text(Player viewer, String key, Map<String, String> values) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(values, "values");
        TagResolver resolver = new Values(values);
        if (MenuTiles.marks(key)) {
            return tiles.lore(viewer, key, resolver);
        }
        return messages.render(viewer, MessageKey.of(key, key), resolver);
    }

    @Override
    public Component render(String raw) {
        Objects.requireNonNull(raw, "raw");
        if (MenuTiles.marks(raw)) {
            return tiles.lore(Audience.empty(), raw);
        }
        return Text.mini(styler.apply(raw, defaultLocale()));
    }

    @Override
    public Component renderFor(Player viewer, String raw, Map<String, String> values) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(raw, "raw");
        Objects.requireNonNull(values, "values");
        if (MenuTiles.marks(raw)) {
            return tiles.lore(viewer, raw, new Values(values));
        }
        return Text.mini(styler.apply(raw, messages.localeOf(viewer)), new Values(values));
    }

    private Locale defaultLocale() {
        return messages.catalog().defaultLocale();
    }

    private record Values(Map<String, String> values) implements TagResolver {

        @Override
        public @Nullable Tag resolve(String name, ArgumentQueue arguments, Context context) {
            String value = values.get(name);
            if (value == null) {
                return null;
            }
            return STYLED.contains(name) ? Tag.inserting(Text.mini(value)) : Tag.inserting(Component.text(value));
        }

        @Override
        public boolean has(String name) {
            return values.containsKey(name);
        }
    }
}
