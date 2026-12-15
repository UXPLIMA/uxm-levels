package com.uxplima.levels.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.DoubleSupplier;

import com.uxplima.levels.application.port.PermissionMultipliers;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.ExperienceEvent;
import com.uxplima.levels.domain.Occurrence;
import com.uxplima.uxmlib.common.KeyedCooldowns;

public final class AwardForEvent {

    public record Payment(ExperienceEvent event, GrantExperience.Outcome outcome) {

        public Payment {
            Objects.requireNonNull(event, "event");
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    public record Result(List<Payment> payments, boolean refusedByPlacedBlock) {

        public Result {
            payments = List.copyOf(payments);
        }

        public boolean isEmpty() {
            return payments.isEmpty();
        }
    }

    private static final Result NOTHING = new Result(List.of(), false);
    private static final Result PLACED = new Result(List.of(), true);

    private final RulesSource rules;
    private final GrantExperience grant;
    private final PermissionMultipliers permissions;
    private final KeyedCooldowns<String> cooldowns;
    private final DoubleSupplier random;

    public AwardForEvent(
            RulesSource rules,
            GrantExperience grant,
            PermissionMultipliers permissions,
            KeyedCooldowns<String> cooldowns,
            DoubleSupplier random) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.grant = Objects.requireNonNull(grant, "grant");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.random = Objects.requireNonNull(random, "random");
    }

    public Result run(UUID player, Occurrence occurrence) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(occurrence, "occurrence");

        if (occurrence instanceof Occurrence.Mined mined && mined.playerPlaced()) {
            return PLACED;
        }

        List<ExperienceEvent> candidates = rules.current().eventsFor(occurrence);
        if (candidates.isEmpty()) {
            return NOTHING;
        }

        List<Payment> payments = new ArrayList<>();
        for (ExperienceEvent event : candidates) {
            if (!permissions.mayEarn(player, event.track())) {
                continue;
            }
            OptionalLong amount = event.payFor(occurrence, random);
            if (amount.isEmpty()) {
                continue;
            }
            if (!cooldowns.take(player, event.cooldownKey(), event.cooldown()).isZero()) {
                continue;
            }
            payments.add(new Payment(
                    event, grant.run(player, event.track(), amount.getAsLong(), GrantExperience.Scaling.SCALED)));
        }
        return new Result(payments, false);
    }
}
