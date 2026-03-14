package com.bloodsmp.managers;

import com.bloodsmp.BloodSMP;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Centralized config manager for core BloodSMP settings.
 * Blood type abilities and weapon configs are read directly from config.yml
 * by their respective classes.
 */
public class ConfigManager {

    private final BloodSMP plugin;

    // ==================== BLOOD SYSTEM ====================
    private int bloodStartingLevel;
    private int bloodMaxLevel;
    private int bloodMinLevel;
    private int bloodMaxWithdraw;
    private int bloodMinAfterWithdraw;
    private boolean bloodDropsAtPlus3;

    // ==================== LAST IMMORTAL ====================
    private boolean lastImmortalEnabled;
    private String lastImmortalMaceName;

    public ConfigManager(BloodSMP plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        // Blood System
        bloodStartingLevel = config.getInt("blood.starting-level", 0);
        bloodMaxLevel = config.getInt("blood.max-level", 3);
        bloodMinLevel = config.getInt("blood.min-level", -3);
        bloodMaxWithdraw = config.getInt("blood.max-withdraw", 3);
        bloodMinAfterWithdraw = config.getInt("blood.min-after-withdraw", 0);
        bloodDropsAtPlus3 = config.getBoolean("blood.drops-at-plus3", true);

        // Last Immortal
        lastImmortalEnabled = config.getBoolean("last-immortal.enabled", true);
        lastImmortalMaceName = config.getString("last-immortal.mace-name", "Blood mace");
    }

    public void saveConfig() {
        FileConfiguration config = plugin.getConfig();

        // Blood System
        config.set("blood.starting-level", bloodStartingLevel);
        config.set("blood.max-level", bloodMaxLevel);
        config.set("blood.min-level", bloodMinLevel);
        config.set("blood.max-withdraw", bloodMaxWithdraw);
        config.set("blood.min-after-withdraw", bloodMinAfterWithdraw);
        config.set("blood.drops-at-plus3", bloodDropsAtPlus3);

        // Last Immortal
        config.set("last-immortal.enabled", lastImmortalEnabled);
        config.set("last-immortal.mace-name", lastImmortalMaceName);

        plugin.saveConfig();
    }

    // ==================== BLOOD SYSTEM GETTERS/SETTERS ====================
    public int getBloodStartingLevel() { return bloodStartingLevel; }
    public void setBloodStartingLevel(int value) { bloodStartingLevel = value; saveConfig(); }
    public int getBloodMaxLevel() { return bloodMaxLevel; }
    public void setBloodMaxLevel(int value) { bloodMaxLevel = value; saveConfig(); }
    public int getBloodMinLevel() { return bloodMinLevel; }
    public void setBloodMinLevel(int value) { bloodMinLevel = value; saveConfig(); }
    public int getBloodMaxWithdraw() { return bloodMaxWithdraw; }
    public void setBloodMaxWithdraw(int value) { bloodMaxWithdraw = value; saveConfig(); }
    public int getBloodMinAfterWithdraw() { return bloodMinAfterWithdraw; }
    public void setBloodMinAfterWithdraw(int value) { bloodMinAfterWithdraw = value; saveConfig(); }
    public boolean isBloodDropsAtPlus3() { return bloodDropsAtPlus3; }
    public void setBloodDropsAtPlus3(boolean value) { bloodDropsAtPlus3 = value; saveConfig(); }

    // ==================== LAST IMMORTAL GETTERS/SETTERS ====================
    public boolean isLastImmortalEnabled() { return lastImmortalEnabled; }
    public void setLastImmortalEnabled(boolean value) { lastImmortalEnabled = value; saveConfig(); }
    public String getLastImmortalMaceName() { return lastImmortalMaceName; }
    public void setLastImmortalMaceName(String value) { lastImmortalMaceName = value; saveConfig(); }
}
