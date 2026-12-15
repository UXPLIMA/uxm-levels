package com.uxplima.levels.adapter.outbound.economy;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmlib.condition.Wallet;

public record CurrencyBackend(String id, Wallet wallet, Currencies currencies, BooleanSupplier present) {

    public enum Currencies {
        NONE,

        OPTIONAL,

        REQUIRED
    }

    public CurrencyBackend {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(wallet, "wallet");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(present, "present");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a currency backend needs a name a file can write");
        }
    }

    public static CurrencyBackend always(String id, Wallet wallet, Currencies currencies) {
        return new CurrencyBackend(id, wallet, currencies, () -> true);
    }

    public boolean isPresent() {
        return present.getAsBoolean();
    }
}
