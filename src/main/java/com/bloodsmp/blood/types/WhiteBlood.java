package com.bloodsmp.blood.types;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.scheduler.BukkitRunnable;

public class WhiteBlood extends BaseBloodType {

    private final Map<UUID, Double> absorbedDamage = new HashMap<>();
    private final Map<UUID, Double> shieldHealth = new HashMap<>();

    public WhiteBlood(BloodSMP plugin) {
        super(plugin);
        plugin.getAbilityTrigger().registerBloodAbility1(BloodType.WHITE, this::useAbility1);
        plugin.getAbilityTrigger().registerBloodAbility2(BloodType.WHITE, this::useUltimate);
    }

    @Override
    public BloodType getBloodType() {
        return BloodType.WHITE;
    }

    // Passive: 10% chance to absorb incoming damage, reducing it by 20% and storing the absorbed amount
    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!canUsePassive(player)) return;

        // Final Shield damage absorption
        UUID uuid = player.getUniqueId();
        if (shieldHealth.containsKey(uuid)) {
            double shield = shieldHealth.get(uuid);
            double damage = event.getDamage();

            if (shield >= damage) {
                shieldHealth.put(uuid, shield - damage);
                event.setCancelled(true);
                player.sendActionBar(Component.text("Shield: ", NamedTextColor.WHITE)
                    .append(Component.text(String.format("%.1f", shield - damage) + " remaining", NamedTextColor.AQUA)));
                return;
            } else {
                event.setDamage(damage - shield);
                shieldHealth.remove(uuid);
                player.sendActionBar(Component.text("Shield broken!", NamedTextColor.RED));
            }
        }

        // Passive absorption chance
        if (Math.random() > 0.10) return;

        double originalDamage = event.getDamage();
        double absorbed = originalDamage * 0.20;
        event.setDamage(originalDamage - absorbed);

        double stored = absorbedDamage.getOrDefault(uuid, 0.0) + absorbed;
        absorbedDamage.put(uuid, stored);

        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.6f, 1.5f);
        player.sendActionBar(Component.text("Absorbed! ", NamedTextColor.WHITE)
            .append(Component.text(String.format("(%.1f stored)", stored), NamedTextColor.GRAY)));

        // Expire stored damage after 5 minutes
        new BukkitRunnable() {
            final double thisAbsorbed = absorbed;
            @Override
            public void run() {
                if (!absorbedDamage.containsKey(uuid)) return;
                double current = absorbedDamage.get(uuid);
                double updated = current - thisAbsorbed;
                if (updated <= 0) {
                    absorbedDamage.remove(uuid);
                } else {
                    absorbedDamage.put(uuid, updated);
                }
            }
        }.runTaskLater(plugin, 6000L); // 5 minutes
    }

    // Ability 1: Stun nearest untrusted player for 3-5 seconds
    private void useAbility1(Player player) {
        if (!canUseAbility1(player)) return;
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Stun");
            return;
        }

        Player target = null;
        double closest = 10;
        for (Player p : player.getWorld().getPlayers()) {
            if (p.equals(player)) continue;
            if (isTrusted(player, p)) continue;
            double dist = p.getLocation().distance(player.getLocation());
            if (dist < closest) {
                closest = dist;
                target = p;
            }
        }

        if (target == null) {
            player.sendActionBar(Component.text("No target nearby!", NamedTextColor.RED));
            return;
        }

        setCooldown(player, "ability1", 150_000L);

        int stunSeconds = 3 + (int) (Math.random() * 3); // 3, 4, or 5
        plugin.getStunManager().stunPlayer(target, stunSeconds * 20);

        player.sendActionBar(Component.text("Stunned " + target.getName() + "! (" + stunSeconds + "s)", NamedTextColor.WHITE));
        target.sendActionBar(Component.text("STUNNED!", NamedTextColor.YELLOW));
        player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5f, 2f);
    }

    // Ultimate: Final Shield - convert stored absorbed damage into a damage shield
    private void useUltimate(Player player) {
        if (!canUseUltimate(player)) return;

        UUID uuid = player.getUniqueId();
        double stored = absorbedDamage.getOrDefault(uuid, 0.0);

        if (stored <= 0) {
            player.sendActionBar(Component.text("No absorbed damage stored!", NamedTextColor.RED));
            return;
        }

        absorbedDamage.remove(uuid);
        shieldHealth.put(uuid, stored);

        player.sendActionBar(Component.text("Final Shield! ", NamedTextColor.WHITE)
            .append(Component.text(String.format("%.1f damage shield", stored), NamedTextColor.AQUA)));
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.5f);

        // Show shield on action bar while active
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!shieldHealth.containsKey(uuid) || !player.isOnline()) {
                    cancel();
                    return;
                }
                double remaining = shieldHealth.get(uuid);
                player.sendActionBar(Component.text("Shield: ", NamedTextColor.WHITE)
                    .append(Component.text(String.format("%.1f", remaining), NamedTextColor.AQUA)));
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }
}
