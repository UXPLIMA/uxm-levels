package com.uxplima.levels.adapter.outbound.economy;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmlib.condition.Wallet;
import org.jspecify.annotations.Nullable;

public final class LevelsWallet implements Wallet {

    private static final char SEPARATOR = ':';

    private volatile Map<String, CurrencyBackend> backends;

    public LevelsWallet(Collection<CurrencyBackend> backends) {
        this.backends = named(backends);
    }

    public void use(Collection<CurrencyBackend> rebuilt) {
        this.backends = named(rebuilt);
    }

    public List<String> names() {
        return List.copyOf(backends.keySet());
    }

    @Override
    public double balance(@Nullable Player player, String currency) {
        Objects.requireNonNull(currency, "currency");
        Named named = Named.of(currency);
        Optional<CurrencyBackend> backend = route(named);
        return backend.isEmpty() ? 0 : backend.get().wallet().balance(player, named.currency());
    }

    @Override
    public boolean withdraw(@Nullable Player player, String currency, double amount) {
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Named named = Named.of(currency);
        Optional<CurrencyBackend> backend = route(named);
        return backend.isPresent() && backend.get().wallet().withdraw(player, named.currency(), amount);
    }

    @Override
    public boolean deposit(@Nullable Player player, String currency, double amount) {
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Named named = Named.of(currency);
        Optional<CurrencyBackend> backend = route(named);
        return backend.isPresent() && backend.get().wallet().deposit(player, named.currency(), amount);
    }

    public Optional<String> problemWith(String written) {
        Objects.requireNonNull(written, "written");
        Named named = Named.of(written);
        CurrencyBackend backend = backends.get(named.backend());
        if (backend == null) {
            return Optional.of("names the economy " + named.backend() + ", which this plugin does not have."
                    + " The ones it has are: " + String.join(", ", names()));
        }
        if (!backend.isPresent()) {
            return Optional.of("names the " + backend.id() + " economy, which this server does not run."
                    + " Install it, or pay in exp or levels, which every server has.");
        }
        return problemWithCurrency(backend, named);
    }

    private static Optional<String> problemWithCurrency(CurrencyBackend backend, Named named) {
        if (named.written() && named.currency().isEmpty()) {
            return Optional.of("names the " + backend.id() + " economy with a colon and no currency after it");
        }
        return switch (backend.currencies()) {
            case NONE ->
                named.written()
                        ? Optional.of("names a currency on the " + backend.id() + " economy, which holds one"
                                + " balance and takes no currency name. Write it as " + backend.id() + " alone.")
                        : Optional.empty();
            case REQUIRED ->
                named.written()
                        ? Optional.empty()
                        : Optional.of("names the " + backend.id() + " economy and no currency, and that economy"
                                + " holds several. Write it as " + backend.id() + SEPARATOR + "the-currency");
            case OPTIONAL -> Optional.empty();
        };
    }

    private Optional<CurrencyBackend> route(Named named) {
        CurrencyBackend backend = backends.get(named.backend());
        if (backend == null || problemWithCurrency(backend, named).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(backend);
    }

    private static Map<String, CurrencyBackend> named(Collection<CurrencyBackend> backends) {
        Objects.requireNonNull(backends, "backends");
        Map<String, CurrencyBackend> byName = new LinkedHashMap<>();
        for (CurrencyBackend backend : backends) {
            if (byName.put(backend.id(), backend) != null) {
                throw new IllegalArgumentException("two currency backends are called " + backend.id());
            }
        }
        return Collections.unmodifiableMap(byName);
    }

    private record Named(String backend, String currency, boolean written) {

        static Named of(String value) {
            String trimmed = value.strip();
            int at = trimmed.indexOf(SEPARATOR);
            if (at < 0) {
                return new Named(trimmed.toLowerCase(Locale.ROOT), "", false);
            }
            return new Named(
                    trimmed.substring(0, at).strip().toLowerCase(Locale.ROOT),
                    trimmed.substring(at + 1).strip(),
                    true);
        }
    }
}
