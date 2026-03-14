package com.bloodsmp.blood;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.managers.PlayerDataManager.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class BloodManager {

    private final BloodSMP plugin;

    public BloodManager(BloodSMP plugin) {
        this.plugin = plugin;
        startNegativeDebuffTask();
    }

    private void startNegativeDebuffTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    int level = getBloodLevel(player);
                    if (level <= -2) {
                        player.addPotionEffect(new PotionEffect(
                            PotionEffectType.SLOWNESS, 40, 0, true, false
                        ));
                    }
                    if (level <= -3) {
                        player.addPotionEffect(new PotionEffect(
                            PotionEffectType.WEAKNESS, 40, 0, true, false
                        ));
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    public BloodType getBloodType(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player);
        return data.getBloodType();
    }

    public void setBloodType(Player player, BloodType type) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player);
        data.setBloodType(type);
        plugin.getPlayerDataManager().savePlayerData(player.getUniqueId());
        if (plugin.getBloodLevelBarManager() != null) {
            plugin.getBloodLevelBarManager().refresh(player);
        }
    }

    public void assignRandomBloodType(Player player) {
        BloodType type = BloodType.getRandom();
        setBloodType(player, type);

        player.sendMessage(Component.text("You have been blessed with ", NamedTextColor.DARK_RED)
            .append(Component.text(type.getDisplayName(), type.getColor()).decorate(TextDecoration.BOLD))
            .append(Component.text("!", NamedTextColor.DARK_RED)));
    }

    public int getBloodLevel(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player);
        return data.getBloodLevel();
    }

    public void setBloodLevel(Player player, int level) {
        int maxLevel = plugin.getConfig().getInt("blood.max-level", 10);
        int minLevel = plugin.getConfig().getInt("blood.min-level", -5);

        level = Math.max(minLevel, Math.min(maxLevel, level));

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player);
        int oldLevel = data.getBloodLevel();
        data.setBloodLevel(level);
        plugin.getPlayerDataManager().savePlayerData(player.getUniqueId());

        // Check for ability unlocks
        checkAbilityUnlocks(player, oldLevel, level);

        // Refresh blood level bar immediately
        if (plugin.getBloodLevelBarManager() != null) {
            plugin.getBloodLevelBarManager().refresh(player);
        }
    }

    public void addBlood(Player player, int amount) {
        int currentLevel = getBloodLevel(player);
        setBloodLevel(player, currentLevel + amount);

        if (amount > 0) {
            player.sendMessage(Component.text("+" + amount + " Blood ", NamedTextColor.GREEN)
                .append(Component.text("(Now at " + getBloodLevel(player) + ")", NamedTextColor.GRAY)));
        } else if (amount < 0) {
            player.sendMessage(Component.text(amount + " Blood ", NamedTextColor.RED)
                .append(Component.text("(Now at " + getBloodLevel(player) + ")", NamedTextColor.GRAY)));
        }
    }

    public void removeBlood(Player player, int amount) {
        addBlood(player, -amount);
    }

    public boolean hasPassive(Player player) {
        return getBloodLevel(player) >= 1;
    }

    public boolean hasAbility1(Player player) {
        return getBloodLevel(player) >= 2;
    }

    public boolean hasUltimate(Player player) {
        return getBloodLevel(player) >= 3;
    }

    private void checkAbilityUnlocks(Player player, int oldLevel, int newLevel) {
        BloodType type = getBloodType(player);
        if (type == null) return;

        // Passive unlock at +1
        if (oldLevel < 1 && newLevel >= 1) {
            player.sendMessage(Component.text("You unlocked your ", NamedTextColor.GOLD)
                .append(Component.text("Passive", NamedTextColor.YELLOW))
                .append(Component.text(" ability!", NamedTextColor.GOLD)));
        }

        // Ability 1 unlock at +2
        if (oldLevel < 2 && newLevel >= 2) {
            player.sendMessage(Component.text("You unlocked ", NamedTextColor.GOLD)
                .append(Component.text("Ability 1", NamedTextColor.YELLOW))
                .append(Component.text("! (Shift + Left Click)", NamedTextColor.GOLD)));
        }

        // Ultimate unlock at +3
        if (oldLevel < 3 && newLevel >= 3) {
            player.sendMessage(Component.text("You unlocked your ", NamedTextColor.GOLD)
                .append(Component.text("Ultimate", NamedTextColor.LIGHT_PURPLE).decorate(TextDecoration.BOLD))
                .append(Component.text("! (Shift + Right Click)", NamedTextColor.GOLD)));
        }
    }

    public boolean canWithdraw(Player player, int amount) {
        int maxWithdraw = plugin.getConfig().getInt("blood.max-withdraw", 3);
        int minAfterWithdraw = plugin.getConfig().getInt("blood.min-after-withdraw", 0);

        if (amount > maxWithdraw) {
            return false;
        }

        int currentLevel = getBloodLevel(player);
        return currentLevel - amount >= minAfterWithdraw;
    }

    public int getMaxWithdraw(Player player) {
        int maxWithdraw = plugin.getConfig().getInt("blood.max-withdraw", 3);
        int minAfterWithdraw = plugin.getConfig().getInt("blood.min-after-withdraw", 0);
        int currentLevel = getBloodLevel(player);

        return Math.min(maxWithdraw, currentLevel - minAfterWithdraw);
    }
}
