package com.bloodsmp.managers;

import com.bloodsmp.BloodSMP;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class TrustManager {

    private final BloodSMP plugin;
    private final File trustFile;
    private final Map<UUID, Set<UUID>> trustedPlayers = new HashMap<>();

    public TrustManager(BloodSMP plugin) {
        this.plugin = plugin;
        this.trustFile = new File(plugin.getDataFolder(), "trust.yml");
        loadTrustData();
    }

    public void trust(Player player, Player target) {
        UUID playerUuid = player.getUniqueId();
        UUID targetUuid = target.getUniqueId();

        trustedPlayers.computeIfAbsent(playerUuid, k -> new HashSet<>()).add(targetUuid);
        saveTrustData();
    }

    public void untrust(Player player, Player target) {
        UUID playerUuid = player.getUniqueId();
        UUID targetUuid = target.getUniqueId();

        Set<UUID> trusted = trustedPlayers.get(playerUuid);
        if (trusted != null) {
            trusted.remove(targetUuid);
            saveTrustData();
        }
    }

    public boolean isTrusted(Player player, Player target) {
        if (player.equals(target)) return true;

        UUID playerUuid = player.getUniqueId();
        UUID targetUuid = target.getUniqueId();

        Set<UUID> trusted = trustedPlayers.get(playerUuid);
        return trusted != null && trusted.contains(targetUuid);
    }

    public Set<UUID> getTrustedPlayers(Player player) {
        return trustedPlayers.getOrDefault(player.getUniqueId(), new HashSet<>());
    }

    public List<String> getTrustedPlayerNames(Player player) {
        List<String> names = new ArrayList<>();
        Set<UUID> trusted = getTrustedPlayers(player);

        for (UUID uuid : trusted) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                names.add(p.getName());
            } else {
                // Try to get offline player name
                String name = Bukkit.getOfflinePlayer(uuid).getName();
                if (name != null) {
                    names.add(name + " (offline)");
                }
            }
        }
        return names;
    }

    private void loadTrustData() {
        if (!trustFile.exists()) return;

        FileConfiguration config = YamlConfiguration.loadConfiguration(trustFile);

        for (String key : config.getKeys(false)) {
            try {
                UUID playerUuid = UUID.fromString(key);
                List<String> trustedList = config.getStringList(key);
                Set<UUID> trusted = new HashSet<>();

                for (String uuidStr : trustedList) {
                    try {
                        trusted.add(UUID.fromString(uuidStr));
                    } catch (IllegalArgumentException ignored) {}
                }

                trustedPlayers.put(playerUuid, trusted);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void saveTrustData() {
        FileConfiguration config = new YamlConfiguration();

        for (Map.Entry<UUID, Set<UUID>> entry : trustedPlayers.entrySet()) {
            List<String> trustedList = new ArrayList<>();
            for (UUID uuid : entry.getValue()) {
                trustedList.add(uuid.toString());
            }
            config.set(entry.getKey().toString(), trustedList);
        }

        try {
            config.save(trustFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save trust data!");
            e.printStackTrace();
        }
    }

    public void saveAllData() {
        saveTrustData();
    }
}
