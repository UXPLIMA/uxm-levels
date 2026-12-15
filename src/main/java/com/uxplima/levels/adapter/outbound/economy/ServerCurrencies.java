package com.uxplima.levels.adapter.outbound.economy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.levels.adapter.outbound.economy.CurrencyBackend.Currencies;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.condition.wallet.EconomyBinding;
import com.uxplima.uxmlib.condition.wallet.EconomyProviders;
import com.uxplima.uxmlib.condition.wallet.ExperienceWallet;
import com.uxplima.uxmlib.condition.wallet.PlayerArguments;
import com.uxplima.uxmlib.condition.wallet.ServerEconomyProviders;
import com.uxplima.uxmlib.condition.wallet.TreasuryWallet;

public final class ServerCurrencies {

    public static final String VAULT = "vault";

    public static final String VAULT_UNLOCKED = "vault-unlocked";

    public static final String PLAYER_POINTS = "playerpoints";

    public static final String ECOBITS = "ecobits";

    public static final String TREASURY = "treasury";

    public static final String EXPERIENCE = "exp";

    public static final String LEVELS = "levels";

    private ServerCurrencies() {}

    public static List<CurrencyBackend> of(String caller, Duration treasuryWait, System.Logger log) {
        Objects.requireNonNull(caller, "caller");
        Objects.requireNonNull(treasuryWait, "treasuryWait");
        Objects.requireNonNull(log, "log");
        EconomyProviders providers = new ServerEconomyProviders(log);
        List<CurrencyBackend> found = new ArrayList<>();
        found.add(bridged(VAULT, Economies.vault(), Currencies.NONE, providers, log));
        found.add(bridged(VAULT_UNLOCKED, Economies.vaultUnlocked(caller), Currencies.NONE, providers, log));
        found.add(bridged(PLAYER_POINTS, Economies.playerPoints(), Currencies.NONE, providers, log));
        found.add(bridged(ECOBITS, Economies.ecoBits(), Currencies.REQUIRED, providers, log));
        found.add(treasury(treasuryWait, providers, log));
        found.add(CurrencyBackend.always(EXPERIENCE, ExperienceWallet.ofPoints(), Currencies.NONE));
        found.add(CurrencyBackend.always(LEVELS, ExperienceWallet.ofLevels(), Currencies.NONE));
        return List.copyOf(found);
    }

    private static CurrencyBackend bridged(
            String id, EconomyBinding binding, Currencies currencies, EconomyProviders providers, System.Logger log) {
        return new CurrencyBackend(
                id,
                new BridgedWallet(binding, providers, PlayerArguments.ofServer(), log),
                currencies,
                () -> providers.provider(binding).isPresent());
    }

    private static CurrencyBackend treasury(Duration waitFor, EconomyProviders providers, System.Logger log) {
        return new CurrencyBackend(
                TREASURY,
                TreasuryWallet.ofServer(waitFor, log),
                Currencies.OPTIONAL,
                () -> providers
                        .service(TreasuryWallet.PLUGIN, TreasuryWallet.PROVIDER)
                        .isPresent());
    }
}
