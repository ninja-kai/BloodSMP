package com.bloodsmp.weapons;

import com.bloodsmp.BloodSMP;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class BloodStaffWeapon extends BaseBloodWeapon {

    private final Set<UUID> mindControlled = new HashSet<>();
    private final Map<UUID, UUID> controllerMap = new HashMap<>(); // victim -> controller
    private final Map<UUID, BukkitTask> chargingPlayers = new HashMap<>();
    private final Map<UUID, BossBar> chargeBars = new HashMap<>();
    private final Map<UUID, Integer> chargeLevel = new HashMap<>();

    // Charge constants
    private static final int MAX_CHARGE_TICKS = 100; // 5 seconds max charge
    private static final int TICKS_PER_HEART = 20; // 1 second per heart of sacrifice

    public BloodStaffWeapon(BloodSMP plugin) {
        super(plugin);
    }

    @Override
    public String getWeaponId() {
        return "blood_staff";
    }

    @Override
    public String getWeaponName() {
        return "Blood Staff";
    }

    @Override
    public Material getBaseMaterial() {
        return Material.NETHERITE_SWORD;
    }

    @Override
    public ItemStack createWeapon() {
        ItemStack item = new ItemStack(getBaseMaterial());
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
            Component.text(getWeaponName(), NamedTextColor.DARK_RED).decorate(
                TextDecoration.BOLD
            )
        );
        meta.lore(
            Arrays.asList(
                Component.text(""),
                Component.text(
                    "A staff of dark blood magic.",
                    NamedTextColor.GRAY
                ),
                Component.text(""),
                Component.text("Ability 1 (F):", NamedTextColor.GOLD),
                Component.text("Mind control 3-4s", NamedTextColor.GRAY),
                Component.text("(target can't be hit)", NamedTextColor.GRAY),
                Component.text("3 min cooldown", NamedTextColor.RED),
                Component.text(""),
                Component.text("Ability 2 (Shift+F):", NamedTextColor.GOLD),
                Component.text("Blood Beam - Charges up,", NamedTextColor.GRAY),
                Component.text("sacrifice 1-5 hearts for", NamedTextColor.GRAY),
                Component.text(
                    "6 hearts damage. Press again to fire.",
                    NamedTextColor.GRAY
                ),
                Component.text("5 min cooldown", NamedTextColor.RED),
                Component.text(""),
                Component.text("Unbreakable", NamedTextColor.BLUE)
            )
        );

        meta.setUnbreakable(true);
        var cmd = meta.getCustomModelDataComponent();
        cmd.setStrings(java.util.List.of("trance"));
        meta.setCustomModelDataComponent(cmd);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
        meta
            .getPersistentDataContainer()
            .set(WEAPON_KEY, PersistentDataType.STRING, getWeaponId());

        item.setItemMeta(meta);
        return item;
    }

    // Prevent damage to mind controlled players
    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (mindControlled.contains(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!isHoldingThisWeapon(player)) return;

        event.setCancelled(true);

        if (player.isSneaking()) {
            // Shift+F = Ability 2 (Blood Beam charge/release)
            startCharging(player);
        } else {
            // F = Ability 1 (Mind Control)
            useAbility1(player);
        }
    }

    // Ability 1: Mind control 3-4s, target can't be hit
    private void useAbility1(Player player) {
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Mind Control");
            return;
        }

        // Find nearest target
        Player target = null;
        double closest = 15;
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
            player.sendActionBar(
                Component.text("No target nearby!", NamedTextColor.RED)
            );
            return;
        }

        setCooldown(player, "ability1", 180000); // 3 minutes

        final Player victim = target;
        mindControlled.add(victim.getUniqueId());
        controllerMap.put(victim.getUniqueId(), player.getUniqueId());

        // Random 3-4 seconds
        int duration = 60 + (int) (Math.random() * 20); // 3-4 seconds in ticks

        player.sendActionBar(
            Component.text(
                "Mind Control! Controlling " + victim.getName(),
                NamedTextColor.DARK_PURPLE
            )
        );
        victim.sendActionBar(
            Component.text("MIND CONTROLLED!", NamedTextColor.DARK_PURPLE)
        );
        player.playSound(
            player.getLocation(),
            Sound.ENTITY_ILLUSIONER_CAST_SPELL,
            1f,
            0.5f
        );

        // Apply blindness to victim
        victim.addPotionEffect(
            new PotionEffect(PotionEffectType.BLINDNESS, duration, 0)
        );

        // Control loop - move victim towards where controller is looking
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (
                    ticks >= duration ||
                    !victim.isOnline() ||
                    !player.isOnline()
                ) {
                    mindControlled.remove(victim.getUniqueId());
                    controllerMap.remove(victim.getUniqueId());
                    if (victim.isOnline()) {
                        victim.sendActionBar(
                            Component.text(
                                "Mind Control ended!",
                                NamedTextColor.GREEN
                            )
                        );
                    }
                    cancel();
                    return;
                }

                // Move victim towards where player is looking
                Location targetLoc = player
                    .getTargetBlock(null, 30)
                    .getLocation()
                    .add(0, 1, 0);
                Vector direction = targetLoc
                    .toVector()
                    .subtract(victim.getLocation().toVector())
                    .normalize();
                victim.setVelocity(
                    direction.multiply(0.3).setY(victim.getVelocity().getY())
                );

                // Particles
                victim
                    .getWorld()
                    .spawnParticle(
                        Particle.WITCH,
                        victim.getLocation().add(0, 1, 0),
                        5,
                        0.3,
                        0.3,
                        0.3,
                        0
                    );

                ticks++;
            }
        }
            .runTaskTimer(plugin, 0L, 1L);
    }

    // Ability 2: Charge-up Blood Beam
    private void startCharging(Player player) {
        UUID uuid = player.getUniqueId();

        // If already charging, release the beam
        if (chargingPlayers.containsKey(uuid)) {
            releaseBeam(player);
            return;
        }

        // Check cooldown
        if (isOnCooldown(player, "ability2")) {
            sendCooldownMessage(player, "Blood Beam");
            return;
        }

        // Check if player has enough health to sacrifice
        if (player.getHealth() <= 2) {
            player.sendActionBar(
                Component.text(
                    "Not enough health to charge!",
                    NamedTextColor.RED
                )
            );
            return;
        }

        // Create boss bar for charge indicator
        BossBar bar = Bukkit.createBossBar(
            "Blood Beam Charging...",
            BarColor.RED,
            BarStyle.SEGMENTED_10
        );
        bar.setProgress(0);
        bar.addPlayer(player);
        chargeBars.put(uuid, bar);
        chargeLevel.put(uuid, 0);

        player.playSound(
            player.getLocation(),
            Sound.BLOCK_BEACON_ACTIVATE,
            0.5f,
            2f
        );

        // Start charging task
        BukkitTask task = new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                // Check if player stopped sneaking or switched weapons
                if (
                    !player.isOnline() ||
                    !player.isSneaking() ||
                    !isHoldingThisWeapon(player)
                ) {
                    cancelCharging(player);
                    cancel();
                    return;
                }

                ticks++;
                int heartsCharged = ticks / TICKS_PER_HEART;
                int maxHearts = Math.min(
                    5,
                    (int) ((player.getHealth() - 1) / 2)
                );

                if (heartsCharged > maxHearts) {
                    heartsCharged = maxHearts;
                }

                chargeLevel.put(uuid, heartsCharged);

                // Update boss bar
                double progress = Math.min(
                    1.0,
                    (double) ticks / MAX_CHARGE_TICKS
                );
                bar.setProgress(progress);
                bar.setTitle(
                    "Blood Beam: " + heartsCharged + " hearts charged"
                );

                // Particles while charging
                player
                    .getWorld()
                    .spawnParticle(
                        Particle.DUST,
                        player.getLocation().add(0, 1.5, 0),
                        5,
                        0.3,
                        0.3,
                        0.3,
                        new Particle.DustOptions(org.bukkit.Color.RED, 1f)
                    );

                // Sound feedback
                if (ticks % 20 == 0 && heartsCharged > 0) {
                    player.playSound(
                        player.getLocation(),
                        Sound.BLOCK_NOTE_BLOCK_BASS,
                        0.5f,
                        0.5f + (heartsCharged * 0.2f)
                    );
                }

                // Auto-release at max charge
                if (ticks >= MAX_CHARGE_TICKS) {
                    releaseBeam(player);
                    cancel();
                }
            }
        }
            .runTaskTimer(plugin, 0L, 1L);

        chargingPlayers.put(uuid, task);
    }

    private void releaseBeam(Player player) {
        UUID uuid = player.getUniqueId();
        int hearts = chargeLevel.getOrDefault(uuid, 0);

        // Clean up
        cancelCharging(player);

        if (hearts <= 0) {
            player.sendActionBar(
                Component.text("Not enough charge!", NamedTextColor.RED)
            );
            return;
        }

        // Find target in line of sight
        Player target = null;
        for (Player p : player.getWorld().getPlayers()) {
            if (p.equals(player)) continue;
            if (isTrusted(player, p)) continue;
            if (p.getLocation().distance(player.getLocation()) > 30) continue;

            // Check if player is roughly in line of sight
            Vector toTarget = p
                .getLocation()
                .toVector()
                .subtract(player.getEyeLocation().toVector())
                .normalize();
            Vector looking = player.getEyeLocation().getDirection();
            if (toTarget.dot(looking) > 0.9) {
                target = p;
                break;
            }
        }

        if (target == null) {
            player.sendActionBar(
                Component.text(
                    "No target in sight! Charge lost.",
                    NamedTextColor.RED
                )
            );
            return;
        }

        // Set 5 minute cooldown
        setCooldown(player, "ability2", 300000);

        // Sacrifice health (hearts charged * 2 HP)
        double sacrifice = hearts * 2;
        player.setHealth(player.getHealth() - sacrifice);

        // Deal 6 hearts (12 HP) true damage
        final Player victim = target;
        double damage = 12;
        double newHealth = Math.max(0, victim.getHealth() - damage);
        victim.setHealth(newHealth);

        // Visual beam effect
        Location start = player.getEyeLocation();
        Location end = victim.getLocation().add(0, 1, 0);
        Vector direction = end
            .toVector()
            .subtract(start.toVector())
            .normalize();
        double distance = start.distance(end);

        for (double d = 0; d < distance; d += 0.5) {
            Location particleLoc = start
                .clone()
                .add(direction.clone().multiply(d));
            particleLoc
                .getWorld()
                .spawnParticle(
                    Particle.DUST,
                    particleLoc,
                    3,
                    new Particle.DustOptions(org.bukkit.Color.RED, 1.5f)
                );
        }

        player.sendActionBar(
            Component.text(
                "Blood Beam! Sacrificed " + hearts + " hearts, dealt 6 hearts!",
                NamedTextColor.DARK_RED
            )
        );
        victim.sendActionBar(
            Component.text("Hit by Blood Beam!", NamedTextColor.RED)
        );
        player.playSound(
            player.getLocation(),
            Sound.ENTITY_ENDER_DRAGON_SHOOT,
            1f,
            1.5f
        );
        victim.playSound(
            victim.getLocation(),
            Sound.ENTITY_PLAYER_HURT,
            1f,
            0.5f
        );
    }

    private void cancelCharging(Player player) {
        UUID uuid = player.getUniqueId();

        BukkitTask task = chargingPlayers.remove(uuid);
        if (task != null) {
            task.cancel();
        }

        BossBar bar = chargeBars.remove(uuid);
        if (bar != null) {
            bar.removeAll();
        }

        chargeLevel.remove(uuid);
    }
}
