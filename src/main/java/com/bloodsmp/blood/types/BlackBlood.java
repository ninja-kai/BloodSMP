package com.bloodsmp.blood.types;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class BlackBlood extends BaseBloodType {

    private final Map<UUID, Integer> charges = new HashMap<>();
    private final Set<Location> domainBlocks = new HashSet<>();

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (domainBlocks.contains(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    public BlackBlood(BloodSMP plugin) {
        super(plugin);
        plugin.getAbilityTrigger().registerBloodAbility1(BloodType.BLACK, this::useAbility1);
        plugin.getAbilityTrigger().registerBloodAbility2(BloodType.BLACK, this::useUltimate);
        startChargeAccumulator();
    }

    @Override
    public BloodType getBloodType() {
        return BloodType.BLACK;
    }

    private int getMaxCharges(Player player) {
        int level = plugin.getBloodManager().getBloodLevel(player);
        if (level >= 3) return 4;
        if (level >= 2) return 3;
        return 2; // level 1
    }

    private void startChargeAccumulator() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    if (!canUsePassive(player)) continue;

                    UUID uuid = player.getUniqueId();
                    int current = charges.getOrDefault(uuid, 0);
                    int max = getMaxCharges(player);

                    if (current < max) {
                        charges.put(uuid, current + 1);
                    }

                    int display = charges.getOrDefault(uuid, 0);
                    player.sendActionBar(Component.text("Charges: " + display + "/" + max, NamedTextColor.DARK_GRAY));
                }
            }
        }.runTaskTimer(plugin, 300L, 300L); // every 15 seconds
    }

    // Passive: below 2 hearts, 20% chance to consume all charges for healing
    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!canUsePassive(player)) return;

        // Check after damage would be applied
        double healthAfter = player.getHealth() - event.getFinalDamage();
        if (healthAfter > 4.0 || healthAfter <= 0) return;

        if (Math.random() > 0.20) return;

        UUID uuid = player.getUniqueId();
        int current = charges.getOrDefault(uuid, 0);
        if (current <= 0) return;

        charges.put(uuid, 0);
        double heal = current * 2.0; // 1 heart (2 HP) per charge

        // Schedule heal for next tick so damage is applied first
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) return;
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + heal));
                player.sendActionBar(Component.text("Charges consumed! +" + current + " hearts!", NamedTextColor.DARK_GRAY));
                player.playSound(player.getLocation(), Sound.ENTITY_WITHER_HURT, 0.5f, 1.5f);
            }
        }.runTaskLater(plugin, 1L);
    }

    // Ability 1: Shadow Summon - spend charges to summon invisible wolves
    private void useAbility1(Player player) {
        if (!canUseAbility1(player)) return;
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Shadow Summon");
            return;
        }

        UUID uuid = player.getUniqueId();
        int current = charges.getOrDefault(uuid, 0);
        if (current <= 0) {
            player.sendActionBar(Component.text("No charges!", NamedTextColor.RED));
            return;
        }

        // Use 1 charge per call - holding the key calls multiple times quickly
        charges.put(uuid, current - 1);

        // Only set cooldown on first wolf (when going from any charges to one less)
        // The cooldown check at the top prevents spam after the batch
        if (!isOnCooldown(player, "ability1_batch")) {
            setCooldown(player, "ability1_batch", 500L); // small window for held input
            // Set the real cooldown after a short delay to allow batching
            new BukkitRunnable() {
                @Override
                public void run() {
                    setCooldown(player, "ability1", 120_000L);
                }
            }.runTaskLater(plugin, 10L);
        }

        spawnShadowWolf(player);
        player.sendActionBar(Component.text("Shadow Wolf summoned! (" + (current - 1) + " charges left)", NamedTextColor.DARK_GRAY));
        player.playSound(player.getLocation(), Sound.ENTITY_WOLF_GROWL, 0.8f, 0.5f);
    }

    private void spawnShadowWolf(Player owner) {
        World world = owner.getWorld();
        Location spawnLoc = owner.getLocation().add(Math.random() * 3 - 1.5, 0, Math.random() * 3 - 1.5);

        Wolf wolf = world.spawn(spawnLoc, Wolf.class, w -> {
            w.setTamed(true);
            w.setOwner(owner);
            w.setInvisible(true);
            w.setSilent(true);
            w.customName(Component.text("Shadow Wolf", NamedTextColor.DARK_GRAY));
        });

        // Find nearest untrusted player to target
        Player target = null;
        double closest = 30;
        for (Player p : world.getPlayers()) {
            if (p.equals(owner)) continue;
            if (isTrusted(owner, p)) continue;
            double dist = p.getLocation().distance(owner.getLocation());
            if (dist < closest) {
                closest = dist;
                target = p;
            }
        }
        if (target != null) {
            wolf.setTarget(target);
        }

        // Remove after 10 seconds
        new BukkitRunnable() {
            @Override
            public void run() {
                if (wolf.isValid()) {
                    wolf.remove();
                }
            }
        }.runTaskLater(plugin, 200L);
    }

    // Ultimate: Domain - barrier bubble using all charges, effects scale with charge count
    private void useUltimate(Player player) {
        if (!canUseUltimate(player)) return;
        if (isOnCooldown(player, "ultimate")) {
            sendCooldownMessage(player, "Domain");
            return;
        }

        UUID uuid = player.getUniqueId();
        int chargesUsed = charges.getOrDefault(uuid, 0);
        if (chargesUsed <= 0) {
            player.sendActionBar(Component.text("No charges!", NamedTextColor.RED));
            return;
        }

        charges.put(uuid, 0);
        setCooldown(player, "ultimate", 240_000L);

        player.sendActionBar(Component.text("DOMAIN EXPANSION! (" + chargesUsed + " charges)", NamedTextColor.DARK_PURPLE));
        player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1f, 0.8f);

        World world = player.getWorld();
        Location center = player.getLocation().getBlock().getLocation().add(0.5, 0, 0.5);
        int radius = 10;
        int durationTicks = 300; // 15 seconds

        List<Location> placedBlocks = new ArrayList<>();
        Map<Location, BlockData> originalBlocks = new HashMap<>();
        int centerY = center.getBlockY();

        // Build walls
        Set<Long> wallPositions = new HashSet<>();
        for (int angle = 0; angle < 360; angle += 2) {
            double rad = Math.toRadians(angle);
            int bx = center.getBlockX() + (int) Math.round(radius * Math.cos(rad));
            int bz = center.getBlockZ() + (int) Math.round(radius * Math.sin(rad));
            long packed = ((long) bx << 32) | (bz & 0xFFFFFFFFL);
            if (!wallPositions.add(packed)) continue;

            int groundY = findGroundY(world, bx, bz, centerY);
            int wallHeight = 12;
            for (int y = groundY; y <= groundY + wallHeight; y++) {
                placeBarrierBlock(world, bx, y, bz, placedBlocks, originalBlocks);
            }
        }

        // Build ceiling
        int ceilY = centerY + 12;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                int bx = center.getBlockX() + x;
                int bz = center.getBlockZ() + z;
                int groundAtEdge = findGroundY(world, bx, bz, centerY);
                int topY = Math.max(ceilY, groundAtEdge + 12);
                placeBarrierBlock(world, bx, topY, bz, placedBlocks, originalBlocks);
            }
        }

        // Build floor
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                int bx = center.getBlockX() + x;
                int bz = center.getBlockZ() + z;
                int groundY = findGroundY(world, bx, bz, centerY);

                Location floorLoc = new Location(world, bx, groundY, bz);
                if (!floorLoc.getBlock().getType().isSolid()) {
                    placeBarrierBlock(world, bx, groundY, bz, placedBlocks, originalBlocks);
                }
                Location belowLoc = new Location(world, bx, groundY - 1, bz);
                if (!belowLoc.getBlock().getType().isSolid()) {
                    placeBarrierBlock(world, bx, groundY - 1, bz, placedBlocks, originalBlocks);
                }
            }
        }

        // Spawn wolves at 4 charges
        if (chargesUsed >= 4) {
            for (int i = 0; i < 5; i++) {
                spawnShadowWolf(player);
            }
        }

        // Apply effects every 2 seconds based on charge tier
        final int charges = chargesUsed;
        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (ticks >= durationTicks) {
                    cancel();
                    return;
                }

                if (ticks % 40 == 0) {
                    for (Player nearby : world.getPlayers()) {
                        if (nearby.getLocation().distance(center) > radius) continue;

                        if (!nearby.equals(player) && !isTrusted(player, nearby)) {
                            // 2+ charges: Slowness + Weakness
                            if (charges >= 2) {
                                nearby.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0));
                                nearby.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 60, 0));
                            }
                            // 4 charges: Blindness
                            if (charges >= 4) {
                                nearby.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0));
                            }
                            nearby.sendActionBar(Component.text("Trapped in the Domain!", NamedTextColor.DARK_PURPLE));
                        }

                        // 3+ charges: Resistance for user and trusted
                        if (charges >= 3 && (nearby.equals(player) || isTrusted(player, nearby))) {
                            nearby.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 0));
                        }
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);

        // Remove dome after duration
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Location loc : placedBlocks) {
                    Block block = loc.getBlock();
                    if (block.getType() == Material.TINTED_GLASS) {
                        BlockData original = originalBlocks.get(loc);
                        if (original != null) {
                            block.setBlockData(original);
                        } else {
                            block.setType(Material.AIR);
                        }
                    }
                }
                domainBlocks.removeAll(placedBlocks);
                world.playSound(center, Sound.ENTITY_WITHER_DEATH, 0.5f, 1.5f);
            }
        }.runTaskLater(plugin, durationTicks);

        for (Player nearby : world.getPlayers()) {
            if (nearby.equals(player)) continue;
            if (nearby.getLocation().distance(center) > radius) continue;
            nearby.playSound(nearby.getLocation(), Sound.ENTITY_ENDERMAN_SCREAM, 0.5f, 0.5f);
        }
    }

    private void placeBarrierBlock(World world, int x, int y, int z,
                                    List<Location> placedBlocks, Map<Location, BlockData> originalBlocks) {
        Location loc = new Location(world, x, y, z);
        Block block = loc.getBlock();
        if (block.getType() != Material.TINTED_GLASS) {
            originalBlocks.put(loc, block.getBlockData().clone());
            block.setType(Material.TINTED_GLASS);
            placedBlocks.add(loc);
            domainBlocks.add(loc);
        }
    }

    private int findGroundY(World world, int x, int z, int referenceY) {
        int scanTop = referenceY + 10;
        int scanBottom = Math.max(world.getMinHeight(), referenceY - 20);

        for (int y = scanTop; y >= scanBottom; y--) {
            Block block = world.getBlockAt(x, y, z);
            Block above = world.getBlockAt(x, y + 1, z);
            if (block.getType().isSolid() && !above.getType().isSolid()) {
                return y;
            }
        }
        return referenceY - 1;
    }
}
