package com.bloodsmp.blood.types;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

public abstract class BaseBloodType implements Listener {

    protected final BloodSMP plugin;

    public BaseBloodType(BloodSMP plugin) {
        this.plugin = plugin;
    }

    public abstract BloodType getBloodType();

    public boolean isThisBloodType(Player player) {
        BloodType type = plugin.getBloodManager().getBloodType(player);
        return type == getBloodType();
    }

    public boolean canUsePassive(Player player) {
        return isThisBloodType(player) && plugin.getBloodManager().hasPassive(player);
    }

    public boolean canUseAbility1(Player player) {
        return isThisBloodType(player) && plugin.getBloodManager().hasAbility1(player);
    }

    public boolean canUseUltimate(Player player) {
        return isThisBloodType(player) && plugin.getBloodManager().hasUltimate(player);
    }

    protected boolean isOnCooldown(Player player, String ability) {
        String key = getBloodType().name().toLowerCase() + "_" + ability;
        return plugin.getCooldownManager().isOnCooldown(player, key);
    }

    protected void setCooldown(Player player, String ability, long milliseconds) {
        String key = getBloodType().name().toLowerCase() + "_" + ability;
        plugin.getCooldownManager().setCooldown(player, key, milliseconds);
    }

    protected long getRemainingCooldown(Player player, String ability) {
        String key = getBloodType().name().toLowerCase() + "_" + ability;
        return plugin.getCooldownManager().getRemainingCooldown(player, key);
    }

    protected void sendCooldownMessage(Player player, String abilityName) {
        String key = getBloodType().name().toLowerCase() + "_" + abilityName.toLowerCase().replace(" ", "_");
        long remaining = plugin.getCooldownManager().getRemainingCooldown(player, key);
        double seconds = remaining / 1000.0;

        player.sendActionBar(Component.text(abilityName + " on cooldown! ", NamedTextColor.RED)
            .append(Component.text(String.format("(%.1fs)", seconds), NamedTextColor.YELLOW)));
    }

    protected boolean isTrusted(Player player, Player target) {
        return plugin.getTrustManager().isTrusted(player, target);
    }
}
