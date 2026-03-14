package com.bloodsmp.listeners;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.managers.PlayerDataManager.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerJoinListener implements Listener {

    private final BloodSMP plugin;

    public PlayerJoinListener(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player);

        // Assign random blood type on first join
        if (data.isFirstJoin()) {
            data.setFirstJoin(false);
            plugin.getBloodManager().assignRandomBloodType(player);
            plugin.getPlayerDataManager().savePlayerData(player.getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.getPlayerDataManager().savePlayerData(player.getUniqueId());
    }
}
