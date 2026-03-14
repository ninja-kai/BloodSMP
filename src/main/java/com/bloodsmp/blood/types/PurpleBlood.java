package com.bloodsmp.blood.types;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public class PurpleBlood extends BaseBloodType {

    private final Set<UUID> vortexActive = new HashSet<>();

    public PurpleBlood(BloodSMP plugin) {
        super(plugin);
        plugin.getAbilityTrigger().registerBloodAbility1(BloodType.PURPLE, this::useAbility1);
        plugin.getAbilityTrigger().registerBloodAbility2(BloodType.PURPLE, this::useUltimate);
    }

    @Override
    public BloodType getBloodType() {
        return BloodType.PURPLE;
    }

    // Passive: 5% chance to phase through an attack
    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!canUsePassive(player)) return;

        if (Math.random() > 0.05) return;

        event.setCancelled(true);

        player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f, 1.5f);
        player.sendActionBar(Component.text("Phased!", NamedTextColor.LIGHT_PURPLE));
    }

    // Ability 1: Teleport behind target, blind them, deal 2 hearts true damage
    private void useAbility1(Player player) {
        if (!canUseAbility1(player)) return;
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Phase Strike");
            return;
        }

        // Ray trace for target
        RayTraceResult result = player.getWorld().rayTraceEntities(
            player.getEyeLocation(),
            player.getEyeLocation().getDirection(),
            10,
            0.5,
            e -> e instanceof Player && !e.equals(player)
        );

        if (result == null || !(result.getHitEntity() instanceof Player victim)) {
            player.sendActionBar(Component.text("No target in sight!", NamedTextColor.RED));
            return;
        }

        if (isTrusted(player, victim)) {
            player.sendActionBar(Component.text("Can't target trusted players!", NamedTextColor.RED));
            return;
        }

        setCooldown(player, "ability1", 120 * 1000L);

        // Particles at origin
        Location origin = player.getLocation();
        origin.getWorld().spawnParticle(Particle.PORTAL, origin.add(0, 1, 0), 40, 0.3, 0.5, 0.3);

        // Teleport behind victim
        Vector behindDir = victim.getLocation().getDirection().normalize().multiply(-1.5);
        Location behind = victim.getLocation().clone().add(behindDir);
        behind.setY(behind.getWorld().getHighestBlockYAt(behind) + 1);

        // Face the victim
        Vector toVictim = victim.getLocation().toVector().subtract(behind.toVector()).normalize();
        behind.setDirection(toVictim);

        player.teleport(behind);

        // Particles at destination
        behind.getWorld().spawnParticle(Particle.PORTAL, behind.clone().add(0, 1, 0), 40, 0.3, 0.5, 0.3);
        behind.getWorld().spawnParticle(
            Particle.DUST,
            behind.clone().add(0, 1, 0),
            15, 0.4, 0.4, 0.4,
            new Particle.DustOptions(Color.PURPLE, 1.5f)
        );

        // Sounds
        player.getWorld().playSound(behind, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.8f);
        player.getWorld().playSound(behind, Sound.ENTITY_VEX_HURT, 0.8f, 0.5f);

        // Blindness
        victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0));

        // 2 hearts (4 HP) true damage
        double newHealth = Math.max(0, victim.getHealth() - 4);
        victim.setHealth(newHealth);

        player.sendActionBar(Component.text("Phase Strike on " + victim.getName() + "!", NamedTextColor.LIGHT_PURPLE));
        victim.sendActionBar(Component.text("Phase Struck!", NamedTextColor.DARK_PURPLE));
        victim.playSound(victim.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 0.8f);
    }

    // Ultimate: Void Vortex - pull enemies in a 10 block radius toward caster for 30 seconds
    private void useUltimate(Player player) {
        if (!canUseUltimate(player)) return;
        if (isOnCooldown(player, "ultimate")) {
            sendCooldownMessage(player, "Void Vortex");
            return;
        }

        setCooldown(player, "ultimate", 180 * 1000L);

        UUID playerId = player.getUniqueId();
        vortexActive.add(playerId);

        player.sendActionBar(Component.text("VOID VORTEX!", NamedTextColor.DARK_PURPLE));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.6f, 0.5f);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.3f);

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                Player caster = plugin.getServer().getPlayer(playerId);
                if (caster == null || !caster.isOnline() || ticks >= 600 || !vortexActive.contains(playerId)) {
                    vortexActive.remove(playerId);
                    if (caster != null && caster.isOnline()) {
                        caster.sendActionBar(Component.text("Void Vortex faded", NamedTextColor.GRAY));
                    }
                    cancel();
                    return;
                }

                Location center = caster.getLocation();

                // Purple particle ring on the ground every 5 ticks
                if (ticks % 5 == 0) {
                    for (int angle = 0; angle < 360; angle += 10) {
                        double rad = Math.toRadians(angle);
                        double x = Math.cos(rad) * 10;
                        double z = Math.sin(rad) * 10;
                        Location ringLoc = center.clone().add(x, 0.2, z);
                        caster.getWorld().spawnParticle(
                            Particle.DUST,
                            ringLoc, 1, 0, 0, 0,
                            new Particle.DustOptions(Color.PURPLE, 1.2f)
                        );
                    }

                    // Ambient purple dust in the air
                    caster.getWorld().spawnParticle(
                        Particle.DUST,
                        center.clone().add(0, 2, 0),
                        8, 5, 2, 5,
                        new Particle.DustOptions(Color.fromRGB(180, 50, 255), 0.8f)
                    );
                }

                // Pull enemies every tick
                for (Player target : caster.getWorld().getPlayers()) {
                    if (target.equals(caster)) continue;
                    if (isTrusted(caster, target)) continue;

                    double dist = target.getLocation().distance(center);
                    if (dist > 10 || dist < 0.5) continue;

                    // Apply slow falling
                    if (!target.hasPotionEffect(PotionEffectType.SLOW_FALLING)) {
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false));
                    }

                    // Pull toward caster - gentle pull
                    Vector pull = center.toVector().subtract(target.getLocation().toVector()).normalize();
                    double strength = 0.08;
                    Vector current = target.getVelocity();
                    target.setVelocity(current.add(pull.multiply(strength)));
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
