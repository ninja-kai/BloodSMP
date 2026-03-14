package com.bloodsmp.weapons;

import com.bloodsmp.BloodSMP;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public class BloodMaceWeapon extends BaseBloodWeapon {

    private final Map<UUID, Integer> chainCount = new HashMap<>();
    private final Map<UUID, Long> lastHitTime = new HashMap<>();
    private final Set<UUID> swingPending = new HashSet<>();

    public BloodMaceWeapon(BloodSMP plugin) {
        super(plugin);
    }

    @Override
    public String getWeaponId() {
        return "blood_mace";
    }

    @Override
    public String getWeaponName() {
        return "Blood Mace";
    }

    @Override
    public Material getBaseMaterial() {
        return Material.MACE;
    }

    @Override
    public ItemStack createWeapon() {
        ItemStack item = new ItemStack(getBaseMaterial());
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(getWeaponName(), NamedTextColor.DARK_RED).decorate(TextDecoration.BOLD));
        meta.lore(Arrays.asList(
            Component.text(""),
            Component.text("A mace dripping with blood.", NamedTextColor.GRAY),
            Component.text(""),
            Component.text("Chain Mechanic:", NamedTextColor.GOLD),
            Component.text("Each hit grants a dash forward.", NamedTextColor.GRAY),
            Component.text("3 consecutive hits = AOE slam", NamedTextColor.GRAY),
            Component.text("(7 block radius, 3 hearts true dmg)", NamedTextColor.GRAY),
            Component.text(""),
            Component.text("Miss a swing = 20s cooldown", NamedTextColor.RED),
            Component.text(""),
            Component.text("Unbreakable", NamedTextColor.BLUE)
        ));

        meta.setUnbreakable(true);
        var cmd = meta.getCustomModelDataComponent();
        cmd.setStrings(java.util.List.of("bloodbath"));
        meta.setCustomModelDataComponent(cmd);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(WEAPON_KEY, PersistentDataType.STRING, getWeaponId());

        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Player player = event.getPlayer();
        if (!isHoldingThisWeapon(player)) return;
        if (isOnCooldown(player, "mace_miss")) return;

        UUID uuid = player.getUniqueId();
        swingPending.add(uuid);

        // Check if this swing connects within 3 seconds
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (swingPending.remove(uuid)) {
                // Swing didn't connect - reset chain and apply cooldown
                int chain = chainCount.getOrDefault(uuid, 0);
                if (chain > 0) {
                    chainCount.remove(uuid);
                    lastHitTime.remove(uuid);
                    setCooldown(player, "mace_miss", 20_000L);
                    player.sendActionBar(Component.text("Mace miss! 20s cooldown!", NamedTextColor.RED));
                    player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.3f, 0.5f);
                }
            }
        }, 60L);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!isHoldingThisWeapon(attacker)) return;
        if (isTrusted(attacker, victim)) return;
        if (isOnCooldown(attacker, "mace_miss")) return;

        UUID uuid = attacker.getUniqueId();
        swingPending.remove(uuid);
        lastHitTime.put(uuid, System.currentTimeMillis());

        int chain = chainCount.getOrDefault(uuid, 0) + 1;
        chainCount.put(uuid, chain);

        // Dash forward after hit
        Vector dashDir = attacker.getLocation().getDirection().normalize().multiply(1.2).setY(0.3);
        attacker.setVelocity(dashDir);
        attacker.playSound(attacker.getLocation(), Sound.ENTITY_BREEZE_CHARGE, 0.5f, 1.5f);

        if (chain >= 3) {
            // AOE slam on third consecutive hit
            chainCount.remove(uuid);
            lastHitTime.remove(uuid);

            Location center = attacker.getLocation();
            attacker.sendActionBar(Component.text("MACE SLAM!", NamedTextColor.DARK_RED));
            attacker.getWorld().playSound(center, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.5f);
            attacker.getWorld().playSound(center, Sound.BLOCK_ANVIL_LAND, 0.8f, 0.5f);

            // Shockwave particles
            for (double radius = 1; radius <= 7; radius += 1) {
                final double r = radius;
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    for (double angle = 0; angle < 360; angle += 10) {
                        double x = r * Math.cos(Math.toRadians(angle));
                        double z = r * Math.sin(Math.toRadians(angle));
                        Location particleLoc = center.clone().add(x, 0.1, z);
                        attacker.getWorld().spawnParticle(Particle.DUST, particleLoc, 2, 0.1, 0.1, 0.1,
                            new Particle.DustOptions(org.bukkit.Color.RED, 1.5f));
                    }
                }, (long) (r - 1));
            }

            // Deal 3 hearts true damage to all enemies in radius
            for (Player nearby : attacker.getWorld().getPlayers()) {
                if (nearby.equals(attacker)) continue;
                if (nearby.getLocation().distance(center) > 7) continue;
                if (isTrusted(attacker, nearby)) continue;

                double newHealth = Math.max(0, nearby.getHealth() - 6);
                nearby.setHealth(newHealth);

                Vector knockback = nearby.getLocation().toVector()
                    .subtract(center.toVector()).normalize().multiply(1.5).setY(0.5);
                nearby.setVelocity(knockback);
                nearby.sendActionBar(Component.text("Mace Slam!", NamedTextColor.DARK_RED));
                nearby.playSound(nearby.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 0.8f);
            }
        } else {
            attacker.sendActionBar(Component.text("Chain: " + chain + "/3", NamedTextColor.GOLD));
        }

        // Reset chain if no hit within 3 seconds
        final int currentChain = chainCount.getOrDefault(uuid, 0);
        if (currentChain > 0) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                Long lastHit = lastHitTime.get(uuid);
                if (lastHit != null && System.currentTimeMillis() - lastHit >= 3000) {
                    chainCount.remove(uuid);
                    lastHitTime.remove(uuid);
                }
            }, 60L);
        }
    }
}
