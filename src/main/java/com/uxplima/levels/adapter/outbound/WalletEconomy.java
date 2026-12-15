package com.uxplima.levels.adapter.outbound;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.levels.adapter.outbound.economy.LevelsWallet;
import com.uxplima.levels.application.port.Economy;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class WalletEconomy implements Economy {

    private static final long HOP_TIMEOUT_SECONDS = 5;

    private final Server server;
    private final Scheduler scheduler;
    private final LevelsWallet wallet;
    private final Supplier<String> currency;
    private final Logger logger;

    public WalletEconomy(
            Server server, Scheduler scheduler, LevelsWallet wallet, Supplier<String> currency, Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public boolean isPresent() {
        return wallet.problemWith(currency.get()).isEmpty();
    }

    @Override
    public boolean has(UUID player, double amount) {
        Objects.requireNonNull(player, "player");
        return withPlayer(player, online -> wallet.balance(online, currency.get()) >= amount, false);
    }

    @Override
    public boolean withdraw(UUID player, double amount) {
        Objects.requireNonNull(player, "player");
        return withPlayer(player, online -> wallet.withdraw(online, currency.get(), amount), false);
    }

    private <T> T withPlayer(UUID player, Function<Player, T> work, T fallback) {
        @Nullable Player online = server.getPlayer(player);
        if (online == null) {
            return fallback;
        }
        if (server.isOwnedByCurrentRegion(online)) {
            return work.apply(online);
        }
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.entity(online, () -> {
            try {
                answer.complete(work.apply(online));
            } catch (RuntimeException failed) {
                answer.completeExceptionally(failed);
            }
        });
        return waitFor(answer, player, fallback);
    }

    private <T> T waitFor(CompletableFuture<T> answer, UUID player, T fallback) {
        try {
            return answer.get(HOP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return fallback;
        } catch (ExecutionException | TimeoutException failed) {
            logger.warn("The balance of {} could not be reached in time, so nothing was taken.", player, failed);
            return fallback;
        }
    }
}
