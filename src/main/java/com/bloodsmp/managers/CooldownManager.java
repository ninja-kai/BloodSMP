package com.bloodsmp.managers;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownManager {

    private final Map<String, Long> cooldowns = new HashMap<>();

    public void setCooldown(Player player, String key, long milliseconds) {
        String cooldownKey = player.getUniqueId() + ":" + key;
        cooldowns.put(cooldownKey, System.currentTimeMillis() + milliseconds);
    }

    public boolean isOnCooldown(Player player, String key) {
        String cooldownKey = player.getUniqueId() + ":" + key;
        Long expiry = cooldowns.get(cooldownKey);
        if (expiry == null) return false;

        if (System.currentTimeMillis() >= expiry) {
            cooldowns.remove(cooldownKey);
            return false;
        }
        return true;
    }

    public long getRemainingCooldown(Player player, String key) {
        String cooldownKey = player.getUniqueId() + ":" + key;
        Long expiry = cooldowns.get(cooldownKey);
        if (expiry == null) return 0;

        long remaining = expiry - System.currentTimeMillis();
        return Math.max(0, remaining);
    }

    public String getRemainingCooldownFormatted(Player player, String key) {
        long remaining = getRemainingCooldown(player, key);
        double seconds = remaining / 1000.0;
        return String.format("%.1f", seconds);
    }

    public void clearCooldown(Player player, String key) {
        String cooldownKey = player.getUniqueId() + ":" + key;
        cooldowns.remove(cooldownKey);
    }

    public void clearAllCooldowns(Player player) {
        String prefix = player.getUniqueId() + ":";
        cooldowns.keySet().removeIf(key -> key.startsWith(prefix));
    }
}
