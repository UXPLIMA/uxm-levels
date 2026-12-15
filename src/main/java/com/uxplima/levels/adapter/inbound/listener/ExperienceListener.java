package com.uxplima.levels.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.levels.application.AwardForEvent;
import com.uxplima.levels.application.port.PlacedBlocks;
import com.uxplima.levels.domain.BlockRef;
import com.uxplima.levels.domain.Occurrence;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ExperienceListener implements Listener {

    private final AwardForEvent awards;
    private final EarningReports reports;
    private final PlacedBlocks placedBlocks;
    private final Scheduler scheduler;

    public ExperienceListener(
            AwardForEvent awards, EarningReports reports, PlacedBlocks placedBlocks, Scheduler scheduler) {
        this.awards = Objects.requireNonNull(awards, "awards");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.placedBlocks = Objects.requireNonNull(placedBlocks, "placedBlocks");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        BlockRef where = new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        boolean placed = placedBlocks.isPlayerPlaced(where);
        placedBlocks.forget(where);
        pay(event.getPlayer(), new Occurrence.Mined(block.getType().name(), where, placed));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return;
        }
        pay(killer, new Occurrence.Killed(event.getEntity().getType().name()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || event.getCaught() == null) {
            return;
        }
        if (!(event.getCaught() instanceof org.bukkit.entity.Item caught)) {
            return;
        }
        pay(
                event.getPlayer(),
                new Occurrence.Fished(caught.getItemStack().getType().name()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        pay(event.getPlayer(), new Occurrence.Ate(event.getItem().getType().name()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack result = event.getRecipe().getResult();
        pay(player, new Occurrence.Crafted(result.getType().name(), Math.max(1, result.getAmount())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        String said = PlainTextComponentSerializer.plainText().serialize(event.message());
        pay(event.getPlayer(), new Occurrence.Spoke(said.strip().length()));
    }

    private void pay(Player player, Occurrence occurrence) {
        UUID id = player.getUniqueId();
        scheduler.async(() -> reports.report(id, awards.run(id, occurrence)));
    }
}
