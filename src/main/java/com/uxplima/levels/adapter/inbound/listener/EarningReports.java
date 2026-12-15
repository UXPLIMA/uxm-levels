package com.uxplima.levels.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.adapter.outbound.ProgressHud;
import com.uxplima.levels.application.AwardForEvent;
import com.uxplima.levels.application.GrantExperience;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.Reward;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class EarningReports {

    private static final long CAP_NOTICE_GAP_MILLIS = 60_000L;

    private final Server server;
    private final RulesSource rules;
    private final Messages messages;
    private final ProgressHud hud;

    private final Map<UUID, Long> lastCapNoticeAt = new ConcurrentHashMap<>();

    public EarningReports(Server server, RulesSource rules, Messages messages, ProgressHud hud) {
        this.server = Objects.requireNonNull(server, "server");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.hud = Objects.requireNonNull(hud, "hud");
    }

    public void report(UUID player, AwardForEvent.Result result) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(result, "result");
        for (AwardForEvent.Payment payment : result.payments()) {
            report(player, payment.event().actionBar(), payment.outcome());
        }
    }

    public void report(UUID player, boolean showOnActionBar, GrantExperience.Outcome outcome) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(outcome, "outcome");
        switch (outcome) {
            case GrantExperience.Outcome.Granted granted -> reportGranted(player, showOnActionBar, granted);
            case GrantExperience.Outcome.CappedOut capped -> reportCapped(player, capped);
            case GrantExperience.Outcome.UnknownTrack ignored -> {}
        }
    }

    private void reportGranted(UUID player, boolean showOnActionBar, GrantExperience.Outcome.Granted granted) {
        Optional<Track> track = rules.current().track(granted.change().after().track());
        if (track.isEmpty()) {
            return;
        }
        Player online = server.getPlayer(player);
        if (online == null) {
            return;
        }
        TagResolver[] tags = new TagResolver[] {
            Text.component("track", TrackText.nameOf(track.get(), online)),
            Text.placeholder("amount", Numbers.grouped(granted.granted())),
            Text.placeholder("level", String.valueOf(granted.change().levelAfter())),
        };
        if (showOnActionBar && granted.granted() > 0L) {
            hud.notifyGain(player, messages.render(online, Keys.GAIN_ACTION_BAR, tags));
        }
        if (granted.change().isLevelUp()) {
            messages.send(online, Keys.LEVEL_UP, tags);
        }
        for (Reward given : granted.automatic()) {
            messages.send(
                    online,
                    Keys.REWARD_GRANTED_AUTOMATICALLY,
                    Text.component("reward", Text.mini(TrackText.read(online, given.name()))));
        }
    }

    private void reportCapped(UUID player, GrantExperience.Outcome.CappedOut capped) {
        Player online = server.getPlayer(player);
        if (online == null) {
            return;
        }
        long now = System.nanoTime() / 1_000_000L;
        Long last = lastCapNoticeAt.get(player);
        if (last != null && now - last < CAP_NOTICE_GAP_MILLIS) {
            return;
        }
        lastCapNoticeAt.put(player, now);
        Optional<Track> track = rules.current().track(capped.track());
        if (track.isEmpty()) {
            return;
        }
        messages.send(online, Keys.HOURLY_CAP_REACHED, TrackText.tagsOf(track.get(), online));
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        lastCapNoticeAt.remove(player);
    }
}
