package com.bloodsmp.blood.types;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;

public class RedBlood extends BaseBloodType {

    private final Set<UUID> bloodArrows = new HashSet<>();
    private final Map<UUID, Long> rageCooldownEndTimes = new HashMap<>();

    public RedBlood(BloodSMP plugin) {
        super(plugin);
        startPassiveTask();
        plugin.getAbilityTrigger().registerBloodAbility1(BloodType.RED, this::useAbility1);
        plugin.getAbilityTrigger().registerBloodAbility2(BloodType.RED, this::useUltimate);
    }

    @Override
    public BloodType getBloodType() {
        return BloodType.RED;
    }

    private void startPassiveTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!canUsePassive(player)) continue;

                    PotionEffect existing = player.getPotionEffect(PotionEffectType.STRENGTH);
                    if (existing == null || existing.getAmplifier() < 1) {
                        player.addPotionEffect(new PotionEffect(
                            PotionEffectType.STRENGTH, 40, 0, false, false
                        ));
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    // Ability 1: Piercing Blood Shots - 3 arrows with red particle trails
    private void useAbility1(Player player) {
        if (!canUseAbility1(player)) return;
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "ability1");
            return;
        }

        setCooldown(player, "ability1", 120_000L);

        player.sendActionBar(Component.text("PIERCING BLOOD SHOTS!", NamedTextColor.RED));
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 0.8f);

        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, false));

        new BukkitRunnable() {
            int shotsFired = 0;

            @Override
            public void run() {
                if (shotsFired >= 3 || !player.isOnline()) {
                    cancel();
                    return;
                }

                Arrow arrow = player.launchProjectile(Arrow.class);
                arrow.setVelocity(player.getEyeLocation().getDirection().normalize().multiply(2.0));
                arrow.setShooter(player);
                arrow.setDamage(0);
                arrow.setPickupStatus(Arrow.PickupStatus.DISALLOWED);
                bloodArrows.add(arrow.getUniqueId());

                player.playSound(player.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1f, 1.2f);

                // Red particle trail
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        if (arrow.isDead() || arrow.isOnGround()) {
                            bloodArrows.remove(arrow.getUniqueId());
                            cancel();
                            return;
                        }
                        arrow.getWorld().spawnParticle(
                            Particle.DUST, arrow.getLocation(), 5, 0.1, 0.1, 0.1,
                            new Particle.DustOptions(Color.RED, 1.2f)
                        );
                    }
                }.runTaskTimer(plugin, 0L, 1L);

                // Cleanup after 5 seconds
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    bloodArrows.remove(arrow.getUniqueId());
                    if (!arrow.isDead()) arrow.remove();
                }, 100L);

                shotsFired++;
            }
        }.runTaskTimer(plugin, 0L, 15L); // ~0.75s between shots
    }

    @EventHandler
    public void onArrowHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!bloodArrows.remove(arrow.getUniqueId())) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;

        event.setCancelled(true);
        arrow.remove();

        Location hitLoc = arrow.getLocation();
        hitLoc.getWorld().spawnParticle(
            Particle.DUST, hitLoc, 15, 0.3, 0.3, 0.3,
            new Particle.DustOptions(Color.RED, 1.5f)
        );

        if (event.getHitEntity() instanceof Player victim) {
            if (isTrusted(shooter, victim)) return;

            double newHealth = Math.max(0, victim.getHealth() - 2);
            victim.setHealth(newHealth);

            shooter.sendActionBar(Component.text("Blood Shot hit!", NamedTextColor.RED));
            victim.sendActionBar(Component.text("Pierced by blood!", NamedTextColor.RED));
            victim.playSound(victim.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 1f);
        }
    }

    // Ability 2: Blood Rage - power scales with wait time after cooldown ends
    private void useUltimate(Player player) {
        if (!canUseUltimate(player)) return;
        if (isOnCooldown(player, "ultimate")) {
            sendCooldownMessage(player, "ultimate");
            return;
        }

        UUID uuid = player.getUniqueId();

        // Calculate wait time since cooldown ended
        long now = System.currentTimeMillis();
        long cooldownEndedAt = rageCooldownEndTimes.getOrDefault(uuid, 0L);
        long waitTimeMs = cooldownEndedAt == 0 ? 300_000L : (now - cooldownEndedAt);
        waitTimeMs = Math.min(waitTimeMs, 300_000L); // cap at 5 minutes

        // Scale factor: 0.0 at 0 wait, 1.0 at 5 minutes
        double scale = waitTimeMs / 300_000.0;

        // Duration: 10-20 seconds based on wait
        int durationTicks = (int) ((10 + (scale * 10)) * 20);

        player.sendActionBar(Component.text("BLOOD RAGE!", NamedTextColor.DARK_RED));
        player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.5f);

        player.getWorld().spawnParticle(
            Particle.DUST, player.getLocation().add(0, 1, 0), 40, 0.6, 0.6, 0.6,
            new Particle.DustOptions(Color.RED, 2f)
        );

        // Strength: I at minimum, II at 60%+ wait
        int strLevel = scale >= 0.6 ? 1 : 0;
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, strLevel));

        // Resistance I at 40%+ wait
        if (scale >= 0.4) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, durationTicks, 0));
        }

        // Speed: I at 20%+, II at 80%+
        if (scale >= 0.2) {
            int speedLevel = scale >= 0.8 ? 1 : 0;
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, speedLevel));
        }

        // Haste: scales up to III at full wait
        if (scale >= 0.3) {
            int hasteLevel = scale >= 0.9 ? 2 : (scale >= 0.6 ? 1 : 0);
            player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, durationTicks, hasteLevel));
        }

        // Glowing while active
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, durationTicks, 0, false, false));

        int waitSeconds = (int) (waitTimeMs / 1000);
        player.sendMessage(Component.text("Blood Rage activated! ", NamedTextColor.DARK_RED)
            .append(Component.text("(Charged " + waitSeconds + "s)", NamedTextColor.GRAY)));

        setCooldown(player, "ultimate", 120_000L);

        // Track when this cooldown will end so we can measure wait time next use
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!isOnCooldown(player, "ultimate")) {
                    rageCooldownEndTimes.put(uuid, System.currentTimeMillis());
                    cancel();
                    return;
                }
            }
        }.runTaskTimer(plugin, 100L, 20L);

        // End message
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                player.sendActionBar(Component.text("Blood Rage faded", NamedTextColor.GRAY));
            }
        }, durationTicks);
    }
}
