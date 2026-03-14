package com.bloodsmp.blood.types;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class SpectralBlood extends BaseBloodType {

    private final Map<UUID, BloodType> originalBloodTypes = new HashMap<>();
    private final Set<UUID> primedMixedBlood = new HashSet<>();
    private final Set<UUID> boostedPlayers = new HashSet<>();

    private static final PotionEffectType[] POSITIVE_EFFECTS = {
        PotionEffectType.SPEED, PotionEffectType.HASTE, PotionEffectType.STRENGTH,
        PotionEffectType.REGENERATION, PotionEffectType.RESISTANCE,
        PotionEffectType.FIRE_RESISTANCE, PotionEffectType.JUMP_BOOST,
        PotionEffectType.NIGHT_VISION
    };

    public SpectralBlood(BloodSMP plugin) {
        super(plugin);
        startDragonEggCheck();
        plugin.getAbilityTrigger().registerBloodAbility1(BloodType.SPECTRAL, this::useAbility1);
        plugin.getAbilityTrigger().registerBloodAbility2(BloodType.SPECTRAL, this::useAbility2);
    }

    @Override
    public BloodType getBloodType() {
        return BloodType.SPECTRAL;
    }

    private void startDragonEggCheck() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    UUID uuid = player.getUniqueId();
                    boolean hasEgg = player.getInventory().contains(Material.DRAGON_EGG);
                    BloodType current = plugin.getBloodManager().getBloodType(player);

                    if (hasEgg && current != BloodType.SPECTRAL) {
                        originalBloodTypes.put(uuid, current);
                        plugin.getBloodManager().setBloodType(player, BloodType.SPECTRAL);
                        if (plugin.getBloodManager().getBloodLevel(player) < 0) {
                            plugin.getBloodManager().setBloodLevel(player, 0);
                        }
                        player.sendMessage(Component.text("The Dragon Egg courses through your veins...", NamedTextColor.AQUA));
                        player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.5f);
                    } else if (!hasEgg && current == BloodType.SPECTRAL) {
                        BloodType original = originalBloodTypes.remove(uuid);
                        if (original == null) original = BloodType.getRandomNonSpectral();
                        plugin.getBloodManager().setBloodType(player, original);
                        player.sendMessage(Component.text("The Spectral Blood fades without the Dragon Egg...", NamedTextColor.GRAY));
                        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.5f, 1f);
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    // Passive 1: Potions last 25% longer
    @EventHandler
    public void onPotionConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        if (!canUsePassive(player)) return;

        ItemStack item = event.getItem();
        if (item.getType() != Material.POTION) return;
        if (!(item.getItemMeta() instanceof PotionMeta potionMeta)) return;

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (PotionEffect effect : player.getActivePotionEffects()) {
                int extendedDuration = (int) (effect.getDuration() * 1.25);
                player.addPotionEffect(new PotionEffect(
                    effect.getType(), extendedDuration, effect.getAmplifier(),
                    effect.isAmbient(), effect.hasParticles()
                ));
            }
            player.sendActionBar(Component.text("Spectral Enhancement! +25% duration", NamedTextColor.AQUA));
        }, 1L);
    }

    // Passive 2 (+3): Healing is 50% more effective
    @EventHandler
    public void onRegainHealth(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!canUsePassive(player)) return;
        if (!plugin.getBloodManager().hasUltimate(player)) return;

        event.setAmount(event.getAmount() * 1.5);
    }

    // Passive 3 (+3): Auto crits
    @EventHandler
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!canUsePassive(attacker)) return;
        if (!plugin.getBloodManager().hasUltimate(attacker)) return;

        event.setDamage(event.getDamage() * 1.5);
        attacker.getWorld().spawnParticle(Particle.CRIT, event.getEntity().getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.1);
    }

    // Ability 1 (+2): Boosted Volume - buff trusted players in 10 block radius
    private void useAbility1(Player player) {
        if (!canUseAbility1(player)) return;
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Boosted Volume");
            return;
        }

        setCooldown(player, "ability1", 60_000L);

        player.sendActionBar(Component.text("BOOSTED VOLUME!", NamedTextColor.AQUA));
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.5f);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 30, 1, 1, 1, 0.05);

        Set<UUID> newlyBoosted = new HashSet<>();

        for (Player nearby : player.getWorld().getPlayers()) {
            if (nearby.equals(player)) continue;
            if (nearby.getLocation().distance(player.getLocation()) > 10) continue;
            if (!isTrusted(player, nearby)) continue;

            boostedPlayers.add(nearby.getUniqueId());
            newlyBoosted.add(nearby.getUniqueId());
            nearby.sendActionBar(Component.text("You've been boosted!", NamedTextColor.AQUA));
            nearby.playSound(nearby.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.5f);
        }

        // Also boost the caster
        boostedPlayers.add(player.getUniqueId());
        newlyBoosted.add(player.getUniqueId());

        // Give random positive effects every 4 seconds while boosted
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 400) { // 20 seconds
                    for (UUID uuid : newlyBoosted) {
                        boostedPlayers.remove(uuid);
                    }
                    cancel();
                    return;
                }

                if (ticks % 80 == 0) {
                    for (UUID uuid : newlyBoosted) {
                        Player p = Bukkit.getPlayer(uuid);
                        if (p == null || !p.isOnline()) continue;
                        if (!boostedPlayers.contains(uuid)) continue;

                        PotionEffectType randomEffect = POSITIVE_EFFECTS[(int) (Math.random() * POSITIVE_EFFECTS.length)];
                        p.addPotionEffect(new PotionEffect(randomEffect, 200, 0, false, true));
                        p.sendActionBar(Component.text("Boost: " + formatEffectName(randomEffect), NamedTextColor.AQUA));
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // Ability 2 (+3): Mixed Blood - next hit applies effect based on target's blood type
    private void useAbility2(Player player) {
        if (!canUseUltimate(player)) return;
        if (isOnCooldown(player, "ultimate")) {
            sendCooldownMessage(player, "Mixed Blood");
            return;
        }

        if (primedMixedBlood.contains(player.getUniqueId())) {
            player.sendActionBar(Component.text("Mixed Blood already primed!", NamedTextColor.YELLOW));
            return;
        }

        primedMixedBlood.add(player.getUniqueId());
        player.sendActionBar(Component.text("Mixed Blood primed! Hit a target!", NamedTextColor.AQUA));
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1.5f);
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.5);

        // Expire after 10 seconds if not used
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (primedMixedBlood.remove(player.getUniqueId())) {
                player.sendActionBar(Component.text("Mixed Blood expired", NamedTextColor.GRAY));
            }
        }, 200L);
    }

    @EventHandler
    public void onMixedBloodHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!primedMixedBlood.remove(attacker.getUniqueId())) return;
        if (isTrusted(attacker, victim)) return;

        setCooldown(attacker, "ultimate", 120_000L);

        BloodType victimBlood = plugin.getBloodManager().getBloodType(victim);
        if (victimBlood == null) victimBlood = BloodType.RED;

        switch (victimBlood) {
            case RED -> {
                attacker.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1));
                attacker.sendActionBar(Component.text("Red Mix: Strength II!", NamedTextColor.RED));
            }
            case BLUE -> {
                attacker.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 200, 4));
                attacker.sendActionBar(Component.text("Blue Mix: Haste V!", NamedTextColor.BLUE));
            }
            case WHITE -> {
                attacker.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 200, 2));
                attacker.sendActionBar(Component.text("White Mix: Resistance III!", NamedTextColor.WHITE));
            }
            case BLACK -> {
                double drain = Math.min(3, victim.getHealth() - 1);
                if (drain > 0) {
                    victim.setHealth(victim.getHealth() - drain);
                    double newHealth = Math.min(attacker.getMaxHealth(), attacker.getHealth() + drain);
                    attacker.setHealth(newHealth);
                }
                attacker.sendActionBar(Component.text("Black Mix: Drained 1.5 hearts!", NamedTextColor.DARK_GRAY));
                victim.sendActionBar(Component.text("Life force drained!", NamedTextColor.RED));
            }
            case GREEN -> {
                org.bukkit.Location feet = victim.getLocation().getBlock().getLocation();
                if (feet.getBlock().getType() == Material.AIR || feet.getBlock().getType() == Material.CAVE_AIR) {
                    feet.getBlock().setType(Material.COBWEB);
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (feet.getBlock().getType() == Material.COBWEB) {
                            feet.getBlock().setType(Material.AIR);
                        }
                    }, 100L);
                }
                victim.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 1));
                attacker.sendActionBar(Component.text("Green Mix: Webbed + Poisoned!", NamedTextColor.GREEN));
                victim.sendActionBar(Component.text("Trapped in webs!", NamedTextColor.GREEN));
            }
            case PURPLE -> {
                attacker.getWorld().spawnParticle(Particle.EXPLOSION, attacker.getLocation().add(0, 1, 0), 5, 0.5, 0.5, 0.5, 0);
                attacker.getWorld().playSound(attacker.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.5f);
                for (Player nearby : attacker.getWorld().getPlayers()) {
                    if (nearby.equals(attacker)) continue;
                    if (nearby.getLocation().distance(attacker.getLocation()) > 5) continue;
                    if (isTrusted(attacker, nearby)) continue;

                    org.bukkit.util.Vector knockback = nearby.getLocation().toVector()
                        .subtract(attacker.getLocation().toVector()).normalize().multiply(1.8).setY(0.6);
                    nearby.setVelocity(knockback);
                    nearby.sendActionBar(Component.text("Blasted away!", NamedTextColor.LIGHT_PURPLE));
                }
                attacker.sendActionBar(Component.text("Purple Mix: Pulse!", NamedTextColor.LIGHT_PURPLE));
            }
            case SPECTRAL -> {
                attacker.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1));
                attacker.sendActionBar(Component.text("Spectral Mix: Strength II!", NamedTextColor.AQUA));
            }
        }

        attacker.playSound(attacker.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 1f, 1.5f);
        victim.playSound(victim.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 1f);
    }

    private String formatEffectName(PotionEffectType type) {
        String name = type.getKey().getKey().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!result.isEmpty()) result.append(" ");
            result.append(word.substring(0, 1).toUpperCase()).append(word.substring(1));
        }
        return result.toString();
    }

    public Map<UUID, BloodType> getOriginalBloodTypes() {
        return originalBloodTypes;
    }
}
