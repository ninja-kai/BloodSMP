package com.bloodsmp.weapons;

import com.bloodsmp.BloodSMP;
import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

public abstract class BaseBloodWeapon implements Listener {

    protected final BloodSMP plugin;
    protected static NamespacedKey WEAPON_KEY;
    private final Map<String, BossBar> cooldownBars = new HashMap<>();

    public BaseBloodWeapon(BloodSMP plugin) {
        this.plugin = plugin;
        WEAPON_KEY = new NamespacedKey(plugin, "blood_weapon");
    }

    public abstract String getWeaponId();

    public abstract String getWeaponName();

    public abstract Material getBaseMaterial();

    public abstract ItemStack createWeapon();

    public boolean isThisWeapon(ItemStack item) {
        if (item == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        String id = meta
            .getPersistentDataContainer()
            .get(WEAPON_KEY, PersistentDataType.STRING);
        return getWeaponId().equals(id);
    }

    public boolean isHoldingThisWeapon(Player player) {
        return isThisWeapon(player.getInventory().getItemInMainHand());
    }

    protected boolean isOnCooldown(Player player, String ability) {
        String key = getWeaponId() + "_" + ability;
        return plugin.getCooldownManager().isOnCooldown(player, key);
    }

    protected void setCooldown(
        Player player,
        String ability,
        long milliseconds
    ) {
        String key = getWeaponId() + "_" + ability;
        plugin.getCooldownManager().setCooldown(player, key, milliseconds);
        // Show boss bar for both ability1 and ability2
        if (ability.equals("ability1") || ability.equals("ability2")) {
            startCooldownBar(player, ability, milliseconds);
        }
    }

    protected void sendCooldownMessage(Player player, String abilityName) {
        String key =
            getWeaponId() + "_" + abilityName.toLowerCase().replace(" ", "_");
        long remaining = plugin
            .getCooldownManager()
            .getRemainingCooldown(player, key);
        double seconds = remaining / 1000.0;

        player.sendActionBar(
            Component.text(
                abilityName + " on cooldown! ",
                NamedTextColor.RED
            ).append(
                Component.text(
                    String.format("(%.1fs)", seconds),
                    NamedTextColor.YELLOW
                )
            )
        );
    }

    protected boolean isTrusted(Player player, Player target) {
        return plugin.getTrustManager().isTrusted(player, target);
    }

    protected void startCooldownBar(
        Player player,
        String abilityName,
        long cooldownMs
    ) {
        String barKey =
            player.getUniqueId() + ":" + getWeaponId() + ":" + abilityName;

        // Remove existing bar if present
        if (cooldownBars.containsKey(barKey)) {
            cooldownBars.get(barKey).removeAll();
        }

        BossBar bar = Bukkit.createBossBar(
            ChatColor.RED + getWeaponName() + " - " + abilityName,
            BarColor.RED,
            BarStyle.SOLID
        );
        bar.addPlayer(player);
        cooldownBars.put(barKey, bar);

        final long cooldownSeconds = cooldownMs / 1000;

        new BukkitRunnable() {
            double timeLeft = cooldownMs / 1000.0;

            @Override
            public void run() {
                if (timeLeft <= 0) {
                    bar.removeAll();
                    cooldownBars.remove(barKey);
                    cancel();
                    return;
                }

                bar.setProgress(Math.max(0, timeLeft / cooldownSeconds));
                bar.setTitle(
                    ChatColor.RED +
                        getWeaponName() +
                        " - " +
                        abilityName +
                        " " +
                        ChatColor.YELLOW +
                        String.format("%.1fs", timeLeft)
                );
                timeLeft -= 0.1;
            }
        }
            .runTaskTimer(plugin, 0L, 2L);
    }
}
