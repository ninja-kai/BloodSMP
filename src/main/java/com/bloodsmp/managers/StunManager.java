package com.bloodsmp.managers;

import com.bloodsmp.BloodSMP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Centralized stun system modeled after AltarSMP's bone cage.
 * Stunned players cannot move, attack, jump, use items, or interact (except eating).
 */
public class StunManager implements Listener {

    private final BloodSMP plugin;
    private final Map<UUID, Long> stunnedPlayers = new HashMap<>();
    private final Map<String, BossBar> stunBars = new HashMap<>();

    public StunManager(BloodSMP plugin) {
        this.plugin = plugin;
    }

    /**
     * Stun a player for the given duration in ticks.
     */
    public void stunPlayer(Player player, int durationTicks) {
        stunnedPlayers.put(
            player.getUniqueId(),
            System.currentTimeMillis() + (durationTicks * 50L)
        );

        player.sendMessage(Component.text("You are stunned!", NamedTextColor.RED));
        player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1f, 1f);

        startStunBar(player, durationTicks);
    }

    /**
     * Check if a player is currently stunned.
     */
    public boolean isStunned(Player player) {
        UUID uuid = player.getUniqueId();
        if (stunnedPlayers.containsKey(uuid)) {
            long endTime = stunnedPlayers.get(uuid);
            if (System.currentTimeMillis() < endTime) {
                return true;
            } else {
                stunnedPlayers.remove(uuid);
            }
        }
        return false;
    }

    /**
     * Remove stun from a player.
     */
    public void removeStun(Player player) {
        stunnedPlayers.remove(player.getUniqueId());
        removeStunBar(player);
    }

    // Block horizontal movement while stunned
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!isStunned(player)) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to != null && (from.getX() != to.getX() || from.getZ() != to.getZ() || to.getY() > from.getY())) {
            // Block horizontal movement and jumping
            event.setTo(from);
        }
    }

    // Block attacking while stunned
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onStunnedAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!isStunned(player)) return;

        event.setCancelled(true);
        player.sendActionBar(Component.text("You cannot attack while stunned!", NamedTextColor.RED));
    }

    // Block interactions while stunned (except eating)
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onStunnedInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isStunned(player)) return;

        // Allow eating food
        ItemStack item = event.getItem();
        if (item != null && item.getType().isEdible()) {
            return;
        }

        event.setCancelled(true);
        player.sendActionBar(Component.text("You cannot do that while stunned!", NamedTextColor.RED));
    }

    private void startStunBar(Player player, int durationTicks) {
        String barKey = player.getUniqueId() + ":stunned";

        // Remove existing bar
        if (stunBars.containsKey(barKey)) {
            stunBars.get(barKey).removeAll();
        }

        BossBar bar = Bukkit.createBossBar(
            ChatColor.WHITE + "STUNNED",
            BarColor.WHITE,
            BarStyle.SOLID
        );
        bar.addPlayer(player);
        stunBars.put(barKey, bar);

        double totalSeconds = durationTicks / 20.0;

        new BukkitRunnable() {
            double timeLeft = totalSeconds;

            @Override
            public void run() {
                if (timeLeft <= 0 || !isStunned(player)) {
                    bar.removeAll();
                    stunBars.remove(barKey);
                    if (player.isOnline()) {
                        player.sendActionBar(Component.text("Stun ended!", NamedTextColor.GREEN));
                    }
                    cancel();
                    return;
                }
                bar.setProgress(Math.max(0, Math.min(1.0, timeLeft / totalSeconds)));
                timeLeft -= 0.1;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private void removeStunBar(Player player) {
        String barKey = player.getUniqueId() + ":stunned";
        BossBar bar = stunBars.remove(barKey);
        if (bar != null) {
            bar.removeAll();
        }
    }
}
