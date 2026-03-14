package com.bloodsmp.blood.types;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public class GreenBlood extends BaseBloodType {

    private final Set<UUID> vineHooks = new HashSet<>();
    private final Map<UUID, Set<Location>> activeWalls = new HashMap<>();

    public GreenBlood(BloodSMP plugin) {
        super(plugin);
        plugin.getAbilityTrigger().registerBloodAbility1(BloodType.GREEN, this::useAbility1);
        plugin.getAbilityTrigger().registerBloodAbility2(BloodType.GREEN, this::useUltimate);
    }

    @Override
    public BloodType getBloodType() {
        return BloodType.GREEN;
    }

    // Passive: 10% chance to cheat death
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!canUsePassive(player)) return;

        double healthAfter = player.getHealth() - event.getFinalDamage();
        if (healthAfter > 0) return;

        if (Math.random() > 0.10) return;

        event.setCancelled(true);
        player.setHealth(player.getMaxHealth());

        player.sendActionBar(Component.text("Death denied!", NamedTextColor.GREEN));
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TOTEM_USE, 1f, 1.2f);
        player.getWorld().spawnParticle(
            Particle.DUST,
            player.getLocation().add(0, 1, 0),
            40, 0.6, 0.8, 0.6,
            new Particle.DustOptions(Color.GREEN, 2f)
        );
        player.getWorld().spawnParticle(
            Particle.HAPPY_VILLAGER,
            player.getLocation().add(0, 1, 0),
            20, 0.5, 0.5, 0.5
        );
    }

    // Ability 1: Vine Whip - launch a hook that pulls and poisons
    private void useAbility1(Player player) {
        if (!canUseAbility1(player)) return;
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Vine Whip");
            return;
        }

        setCooldown(player, "ability1", 45 * 1000L);

        player.sendActionBar(Component.text("VINE WHIP!", NamedTextColor.GREEN));
        player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_THROW, 1f, 0.7f);

        FishHook hook = player.launchProjectile(FishHook.class);
        hook.setVelocity(player.getEyeLocation().getDirection().normalize().multiply(2.0));
        vineHooks.add(hook.getUniqueId());

        // Green particle trail
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (hook.isDead() || ticks > 60) {
                    vineHooks.remove(hook.getUniqueId());
                    if (!hook.isDead()) hook.remove();
                    cancel();
                    return;
                }
                hook.getWorld().spawnParticle(
                    Particle.DUST,
                    hook.getLocation(), 3, 0.1, 0.1, 0.1,
                    new Particle.DustOptions(Color.GREEN, 1f)
                );
                ticks++;
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    @EventHandler
    public void onVineHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof FishHook hook)) return;
        if (!vineHooks.remove(hook.getUniqueId())) return;
        if (!(hook.getShooter() instanceof Player shooter)) return;

        event.setCancelled(true);
        hook.remove();

        if (!(event.getHitEntity() instanceof Player victim)) return;
        if (isTrusted(shooter, victim)) return;

        // Pull toward caster
        Vector pull = shooter.getLocation().toVector()
            .subtract(victim.getLocation().toVector())
            .normalize().multiply(1.5).setY(0.4);
        victim.setVelocity(pull);

        // Poison
        victim.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 0));

        victim.getWorld().playSound(victim.getLocation(), Sound.BLOCK_GRASS_BREAK, 1f, 0.5f);
        victim.getWorld().spawnParticle(
            Particle.DUST,
            victim.getLocation().add(0, 1, 0),
            15, 0.3, 0.3, 0.3,
            new Particle.DustOptions(Color.GREEN, 1.5f)
        );

        shooter.sendActionBar(Component.text("Vine Whip hit " + victim.getName() + "!", NamedTextColor.GREEN));
        victim.sendActionBar(Component.text("Snared by Vine Whip!", NamedTextColor.GREEN));
    }

    // Ultimate: Earth's Defense - circular leaf wall
    private void useUltimate(Player player) {
        if (!canUseUltimate(player)) return;
        if (isOnCooldown(player, "ultimate")) {
            sendCooldownMessage(player, "Earth's Defense");
            return;
        }

        setCooldown(player, "ultimate", 300 * 1000L);

        player.sendActionBar(Component.text("EARTH'S DEFENSE!", NamedTextColor.DARK_GREEN));
        player.playSound(player.getLocation(), Sound.BLOCK_GRASS_PLACE, 1f, 0.5f);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 0.8f, 0.5f);

        Set<Location> wallBlocks = new HashSet<>();
        Location center = player.getLocation().getBlock().getLocation();
        int radius = 12;

        // Build circular wall 4 blocks tall
        for (int angle = 0; angle < 360; angle += 3) {
            double rad = Math.toRadians(angle);
            int bx = (int) Math.round(center.getX() + Math.cos(rad) * radius);
            int bz = (int) Math.round(center.getZ() + Math.sin(rad) * radius);
            int baseY = center.getWorld().getHighestBlockYAt(bx, bz);

            for (int dy = 0; dy < 4; dy++) {
                Location loc = new Location(center.getWorld(), bx, baseY + dy, bz);
                Block block = loc.getBlock();
                if (block.getType().isAir()) {
                    block.setType(Material.OAK_LEAVES);
                    wallBlocks.add(loc);
                }
            }
        }

        UUID playerId = player.getUniqueId();
        activeWalls.put(playerId, wallBlocks);

        // Thorn damage task - hurts nearby enemies every 10 ticks
        new BukkitRunnable() {
            @Override
            public void run() {
                Set<Location> blocks = activeWalls.get(playerId);
                if (blocks == null || blocks.isEmpty()) {
                    cancel();
                    return;
                }

                for (Player nearby : center.getWorld().getPlayers()) {
                    if (nearby.equals(player)) continue;
                    if (isTrusted(player, nearby)) continue;

                    Location pLoc = nearby.getLocation();
                    for (Location wallLoc : blocks) {
                        if (pLoc.distanceSquared(wallLoc) <= 4) { // within 2 blocks
                            nearby.damage(2.0); // 1 heart
                            nearby.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 60, 0));
                            nearby.getWorld().spawnParticle(
                                Particle.DUST,
                                nearby.getLocation().add(0, 1, 0),
                                8, 0.3, 0.3, 0.3,
                                new Particle.DustOptions(Color.GREEN, 1f)
                            );
                            break;
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 10L, 10L);

        // Remove wall after 1 minute
        new BukkitRunnable() {
            @Override
            public void run() {
                Set<Location> blocks = activeWalls.remove(playerId);
                if (blocks == null) return;

                for (Location loc : blocks) {
                    if (loc.getBlock().getType() == Material.OAK_LEAVES) {
                        loc.getBlock().setType(Material.AIR);
                    }
                }

                Player p = Bukkit.getPlayer(playerId);
                if (p != null && p.isOnline()) {
                    p.sendActionBar(Component.text("Earth's Defense faded", NamedTextColor.GRAY));
                }
            }
        }.runTaskLater(plugin, 1200L);
    }

    // Prevent others from breaking wall leaves
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Location loc = event.getBlock().getLocation();
        Player breaker = event.getPlayer();

        for (Map.Entry<UUID, Set<Location>> entry : activeWalls.entrySet()) {
            if (entry.getValue().contains(loc)) {
                // Owner can break their own wall
                if (breaker.getUniqueId().equals(entry.getKey())) {
                    entry.getValue().remove(loc);
                    return;
                }
                event.setCancelled(true);
                breaker.sendActionBar(Component.text("These leaves are unbreakable!", NamedTextColor.RED));
                return;
            }
        }
    }
}
