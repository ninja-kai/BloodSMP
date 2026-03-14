package com.bloodsmp.managers;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class PlayerDataManager {

    private final BloodSMP plugin;
    private final File dataFolder;
    private final Map<UUID, PlayerData> playerDataCache = new HashMap<>();

    public PlayerDataManager(BloodSMP plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    public PlayerData getPlayerData(Player player) {
        return getPlayerData(player.getUniqueId());
    }

    public PlayerData getPlayerData(UUID uuid) {
        if (playerDataCache.containsKey(uuid)) {
            return playerDataCache.get(uuid);
        }

        PlayerData data = loadPlayerData(uuid);
        playerDataCache.put(uuid, data);
        return data;
    }

    private PlayerData loadPlayerData(UUID uuid) {
        File file = new File(dataFolder, uuid.toString() + ".yml");

        if (!file.exists()) {
            return new PlayerData(uuid);
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        PlayerData data = new PlayerData(uuid);

        data.setBloodLevel(config.getInt("blood-level", 0));

        String typeStr = config.getString("blood-type", null);
        if (typeStr != null) {
            try {
                data.setBloodType(BloodType.valueOf(typeStr));
            } catch (IllegalArgumentException e) {
                data.setBloodType(null);
            }
        }

        data.setFirstJoin(config.getBoolean("first-join", true));

        return data;
    }

    public void savePlayerData(UUID uuid) {
        PlayerData data = playerDataCache.get(uuid);
        if (data == null) return;

        File file = new File(dataFolder, uuid.toString() + ".yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        config.set("blood-level", data.getBloodLevel());
        config.set(
            "blood-type",
            data.getBloodType() != null ? data.getBloodType().name() : null
        );
        config.set("first-join", data.isFirstJoin());

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save player data for " + uuid);
            e.printStackTrace();
        }
    }

    public void saveAllData() {
        for (UUID uuid : playerDataCache.keySet()) {
            savePlayerData(uuid);
        }
    }

    public void removeFromCache(UUID uuid) {
        savePlayerData(uuid);
        playerDataCache.remove(uuid);
    }

    public static class PlayerData {

        private final UUID uuid;
        private int bloodLevel;
        private BloodType bloodType;
        private boolean firstJoin;

        public PlayerData(UUID uuid) {
            this.uuid = uuid;
            this.bloodLevel = 0;
            this.bloodType = null;
            this.firstJoin = true;
        }

        public UUID getUuid() {
            return uuid;
        }

        public int getBloodLevel() {
            return bloodLevel;
        }

        public void setBloodLevel(int bloodLevel) {
            this.bloodLevel = bloodLevel;
        }

        public BloodType getBloodType() {
            return bloodType;
        }

        public void setBloodType(BloodType bloodType) {
            this.bloodType = bloodType;
        }

        public boolean isFirstJoin() {
            return firstJoin;
        }

        public void setFirstJoin(boolean firstJoin) {
            this.firstJoin = firstJoin;
        }
    }
}
