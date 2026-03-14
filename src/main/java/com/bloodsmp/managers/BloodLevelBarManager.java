package com.bloodsmp.managers;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Maintains a persistent boss bar showing each player's blood level.
 * The bar fills from the minimum level (-5) to the maximum (10).
 */
public class BloodLevelBarManager implements Listener {

    private final BloodSMP plugin;
    private final Map<UUID, BossBar> bars = new HashMap<>();

    // Config defaults; keep in sync with config.yml
    private static final int MIN_LEVEL = -3;
    private static final int MAX_LEVEL = 3;
    private static final int TOTAL_RANGE = MAX_LEVEL - MIN_LEVEL; // 6

    public BloodLevelBarManager(BloodSMP plugin) {
        this.plugin = plugin;
        startUpdateTask();
    }

    // Create / update bar for a player
    public void showBar(Player player) {
        UUID uuid = player.getUniqueId();
        if (bars.containsKey(uuid)) return; // already created

        BossBar bar = Bukkit.createBossBar(
            buildTitle(player),
            resolveBarColor(plugin.getBloodManager().getBloodType(player)),
            BarStyle.SEGMENTED_10
        );
        bar.addPlayer(player);
        bars.put(uuid, bar);
    }

    public void removeBar(Player player) {
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) bar.removeAll();
    }

    /** Call this whenever a player's blood level changes to refresh immediately. */
    public void refresh(Player player) {
        BossBar bar = bars.get(player.getUniqueId());
        if (bar == null) {
            showBar(player);
            bar = bars.get(player.getUniqueId());
            if (bar == null) return;
        }
        updateBar(player, bar);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Slight delay so player data is fully loaded
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> showBar(player), 5L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeBar(event.getPlayer());
    }

    private void startUpdateTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    BossBar bar = bars.get(player.getUniqueId());
                    if (bar == null) {
                        showBar(player);
                        continue;
                    }
                    updateBar(player, bar);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // update every second
    }

    private void updateBar(Player player, BossBar bar) {
        int level = plugin.getBloodManager().getBloodLevel(player);
        BloodType type = plugin.getBloodManager().getBloodType(player);

        // Progress: clamp level to [MIN, MAX], map to 0.0–1.0
        double progress = Math.max(0.0, Math.min(1.0,
            (double)(level - MIN_LEVEL) / TOTAL_RANGE));

        bar.setProgress(progress);
        bar.setTitle(buildTitle(player));
        bar.setColor(resolveBarColor(type));
    }

    private String buildTitle(Player player) {
        int level = plugin.getBloodManager().getBloodLevel(player);
        BloodType type = plugin.getBloodManager().getBloodType(player);

        String typeName = type != null ? type.getDisplayName() : "No Blood";
        String color = type != null ? switch (type) {
            case RED -> "§c";
            case BLUE -> "§9";
            case WHITE -> "§f";
            case BLACK -> "§8";
            case GREEN -> "§a";
            case PURPLE -> "§d";
            case SPECTRAL -> "§b";
        } : "§7";

        return color + typeName + " §7| §eBlood Level: " + color + level;
    }

    private BarColor resolveBarColor(BloodType type) {
        if (type == null) return BarColor.WHITE;
        return switch (type) {
            case RED -> BarColor.RED;
            case BLUE -> BarColor.BLUE;
            case WHITE -> BarColor.WHITE;
            case BLACK -> BarColor.PURPLE;
            case GREEN -> BarColor.GREEN;
            case PURPLE -> BarColor.PINK;
            case SPECTRAL -> BarColor.YELLOW;
        };
    }
}
