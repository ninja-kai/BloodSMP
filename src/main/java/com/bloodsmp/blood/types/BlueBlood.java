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
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public class BlueBlood extends BaseBloodType {

    private final NamespacedKey flowStateKey = new NamespacedKey("bloodsmp", "flow_state_speed");

    private final Map<UUID, Double> distanceSprinted = new HashMap<>();
    private final Map<UUID, Location> lastSprintLocation = new HashMap<>();

    private final Map<UUID, Integer> dashCharges = new HashMap<>();
    private final Map<UUID, Long> dashChargeTimestamps = new HashMap<>();

    private final Set<UUID> dashing = new HashSet<>();
    private final Set<UUID> webBlocked = new HashSet<>();
    private final Set<UUID> lightningOnHit = new HashSet<>();

    public BlueBlood(BloodSMP plugin) {
        super(plugin);
        startPassiveTask();
        plugin.getAbilityTrigger().registerBloodAbility1(BloodType.BLUE, this::useAbility1);
        plugin.getAbilityTrigger().registerBloodAbility2(BloodType.BLUE, this::useUltimate);
    }

    @Override
    public BloodType getBloodType() {
        return BloodType.BLUE;
    }

    // Passive 1: Speed 1 permanent
    private void startPassiveTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!canUsePassive(player)) continue;

                    player.addPotionEffect(new PotionEffect(
                        PotionEffectType.SPEED, 40, 0, false, false
                    ));
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    // Passive 2: Flow State - sprint speed increases the more you sprint
    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!canUseAbility1(player)) return; // +2 blood required

        UUID uuid = player.getUniqueId();

        if (!player.isSprinting()) {
            if (distanceSprinted.containsKey(uuid)) {
                resetFlowState(player);
            }
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getBlockX() == to.getBlockX() && from.getBlockZ() == to.getBlockZ()) return;

        double dist = from.distance(to);
        if (dist > 5) return; // teleport, ignore

        Location lastLoc = lastSprintLocation.get(uuid);
        lastSprintLocation.put(uuid, to.clone());

        if (lastLoc == null) return;

        double totalDist = distanceSprinted.getOrDefault(uuid, 0.0) + dist;
        distanceSprinted.put(uuid, totalDist);

        // Every 10 blocks, increase speed by 0.2x, capping at 2x (so +1.0 total bonus)
        // Base sprint speed modifier attribute is ~0.1, so we add up to 0.1 (doubles it)
        double bonusMultiplier = Math.min(1.0, Math.floor(totalDist / 10.0) * 0.2);
        if (bonusMultiplier <= 0) return;

        // Convert multiplier to attribute amount: base movement speed is 0.1, so +0.1 = 2x
        double attributeBonus = bonusMultiplier * 0.1;

        AttributeInstance attr = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (attr == null) return;

        // Remove old modifier and add new one
        attr.removeModifier(flowStateKey);
        attr.addTransientModifier(new AttributeModifier(
            flowStateKey, attributeBonus, AttributeModifier.Operation.ADD_NUMBER
        ));
    }

    private void resetFlowState(Player player) {
        UUID uuid = player.getUniqueId();
        distanceSprinted.remove(uuid);
        lastSprintLocation.remove(uuid);

        AttributeInstance attr = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (attr != null) {
            attr.removeModifier(flowStateKey);
        }
    }

    // Ability 1: Frame Dash
    private void useAbility1(Player player) {
        if (!canUseAbility1(player)) return;
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "ability1");
            return;
        }

        UUID uuid = player.getUniqueId();
        boolean hasUpgrade = plugin.getBloodManager().hasUltimate(player); // +3 blood

        // Handle dash charges at +3 blood
        if (hasUpgrade) {
            int charges = dashCharges.getOrDefault(uuid, 0);
            if (charges > 0) {
                performDash(player);
                dashCharges.put(uuid, charges - 1);
                if (charges - 1 <= 0) {
                    setCooldown(player, "ability1", 90_000L);
                }
                return;
            }

            // Grant 2 charges
            dashCharges.put(uuid, 1); // use one now, 1 remaining
            performDash(player);

            // Second charge expires after 5 seconds if unused
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (dashCharges.getOrDefault(uuid, 0) > 0) {
                    dashCharges.remove(uuid);
                    setCooldown(player, "ability1", 90_000L);
                    player.sendActionBar(Component.text("Dash charge expired", NamedTextColor.GRAY));
                }
            }, 100L);
        } else {
            performDash(player);
            setCooldown(player, "ability1", 90_000L);
        }
    }

    private void performDash(Player player) {
        UUID uuid = player.getUniqueId();

        player.sendActionBar(Component.text("FRAME DASH!", NamedTextColor.AQUA));
        player.playSound(player.getLocation(), Sound.ENTITY_BREEZE_CHARGE, 1f, 1.2f);

        Vector direction = player.getEyeLocation().getDirection().normalize();
        player.setVelocity(direction.multiply(2.5));

        dashing.add(uuid);
        player.setInvulnerable(true);

        Set<UUID> alreadyHit = new HashSet<>();

        new BukkitRunnable() {
            int ticks = 0;
            Location lastPos = player.getLocation();

            @Override
            public void run() {
                ticks++;

                // Dash lasts about 10 blocks (~8 ticks at this velocity)
                if (ticks > 10 || !player.isOnline()) {
                    dashing.remove(uuid);
                    player.setInvulnerable(false);
                    cancel();
                    return;
                }

                // Trail particles
                player.getWorld().spawnParticle(
                    Particle.DUST, player.getLocation().add(0, 1, 0), 8, 0.2, 0.3, 0.2,
                    new Particle.DustOptions(Color.AQUA, 1.2f)
                );

                // Check for players hit during dash
                for (Player nearby : player.getWorld().getPlayers()) {
                    if (nearby.equals(player)) continue;
                    if (alreadyHit.contains(nearby.getUniqueId())) continue;
                    if (isTrusted(player, nearby)) continue;
                    if (nearby.getLocation().distance(player.getLocation()) > 2.5) continue;

                    alreadyHit.add(nearby.getUniqueId());

                    // 2 hearts true damage (4 HP)
                    double newHealth = Math.max(0, nearby.getHealth() - 4);
                    nearby.setHealth(newHealth);

                    nearby.sendActionBar(Component.text("Dashed through!", NamedTextColor.RED));
                    nearby.playSound(nearby.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 1.2f);
                    player.sendActionBar(Component.text("Hit " + nearby.getName() + "!", NamedTextColor.AQUA));

                    nearby.getWorld().spawnParticle(
                        Particle.DAMAGE_INDICATOR, nearby.getLocation().add(0, 1, 0),
                        8, 0.3, 0.3, 0.3, 0
                    );
                }

                lastPos = player.getLocation();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // Ability 2: Jackpot - random buffs with max 1 debuff
    private void useUltimate(Player player) {
        if (!canUseUltimate(player)) return;
        if (isOnCooldown(player, "ultimate")) {
            sendCooldownMessage(player, "ultimate");
            return;
        }

        setCooldown(player, "ultimate", 180_000L);

        UUID uuid = player.getUniqueId();
        ThreadLocalRandom rand = ThreadLocalRandom.current();
        int durationTicks = 30 * 20;

        // Roll 2-4 buffs
        int buffCount = rand.nextInt(2, 5);
        List<String> buffs = new ArrayList<>(List.of("absorption", "haste", "speed", "lightning"));
        List<String> debuffs = new ArrayList<>(List.of("no_webs", "slowness", "glowing"));

        List<String> rolledBuffs = new ArrayList<>();
        for (int i = 0; i < buffCount && !buffs.isEmpty(); i++) {
            int idx = rand.nextInt(buffs.size());
            rolledBuffs.add(buffs.remove(idx));
        }

        // Max 1 debuff (50% chance to get one)
        String rolledDebuff = null;
        if (rand.nextBoolean() && !debuffs.isEmpty()) {
            rolledDebuff = debuffs.get(rand.nextInt(debuffs.size()));
        }

        player.sendActionBar(Component.text("JACKPOT!", NamedTextColor.GOLD));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
        player.getWorld().spawnParticle(
            Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0),
            30, 0.5, 0.5, 0.5, 0.2
        );

        StringBuilder msg = new StringBuilder();

        for (String buff : rolledBuffs) {
            switch (buff) {
                case "absorption" -> {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, durationTicks, 1)); // +5 hearts
                    msg.append("+5 Hearts, ");
                }
                case "haste" -> {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, durationTicks, 1));
                    msg.append("Haste II, ");
                }
                case "speed" -> {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, 1));
                    msg.append("Speed II, ");
                }
                case "lightning" -> {
                    lightningOnHit.add(uuid);
                    msg.append("Lightning Strikes, ");
                    Bukkit.getScheduler().runTaskLater(plugin, () -> lightningOnHit.remove(uuid), durationTicks);
                }
            }
        }

        if (rolledDebuff != null) {
            switch (rolledDebuff) {
                case "no_webs" -> {
                    webBlocked.add(uuid);
                    msg.append("Can't Place Webs, ");
                    Bukkit.getScheduler().runTaskLater(plugin, () -> webBlocked.remove(uuid), durationTicks);
                }
                case "slowness" -> {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, durationTicks, 0));
                    msg.append("Slowness I, ");
                }
                case "glowing" -> {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, durationTicks, 0, false, false));
                    msg.append("Glowing, ");
                }
            }
        }

        String rollText = msg.length() > 2 ? msg.substring(0, msg.length() - 2) : "Nothing";
        player.sendMessage(Component.text("Jackpot Roll: ", NamedTextColor.GOLD)
            .append(Component.text(rollText, NamedTextColor.YELLOW)));

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                player.sendActionBar(Component.text("Jackpot effects expired", NamedTextColor.GRAY));
            }
        }, durationTicks);
    }

    // Lightning on hit listener (Jackpot buff)
    @EventHandler
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!lightningOnHit.contains(attacker.getUniqueId())) return;
        if (isTrusted(attacker, victim)) return;

        victim.getWorld().strikeLightningEffect(victim.getLocation());
        double newHealth = Math.max(0, victim.getHealth() - 2);
        victim.setHealth(newHealth);
    }

    // Block web placing (Jackpot debuff)
    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!webBlocked.contains(event.getPlayer().getUniqueId())) return;
        if (event.getBlock().getType() == Material.COBWEB) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("Can't place webs during Jackpot!", NamedTextColor.RED));
        }
    }
}
