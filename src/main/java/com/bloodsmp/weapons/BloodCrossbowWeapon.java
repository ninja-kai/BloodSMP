package com.bloodsmp.weapons;

import com.bloodsmp.BloodSMP;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

public class BloodCrossbowWeapon extends BaseBloodWeapon {

    private final Set<UUID> bloodShotActive = new HashSet<>();
    private final Set<UUID> bloodArrows = new HashSet<>();

    public BloodCrossbowWeapon(BloodSMP plugin) {
        super(plugin);
    }

    @Override
    public String getWeaponId() {
        return "blood_crossbow";
    }

    @Override
    public String getWeaponName() {
        return "Blood Crossbow";
    }

    @Override
    public Material getBaseMaterial() {
        return Material.CROSSBOW;
    }

    @Override
    public ItemStack createWeapon() {
        ItemStack item = new ItemStack(getBaseMaterial());
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(getWeaponName(), NamedTextColor.DARK_RED).decorate(TextDecoration.BOLD));
        meta.lore(Arrays.asList(
            Component.text(""),
            Component.text("A crossbow imbued with blood.", NamedTextColor.GRAY),
            Component.text(""),
            Component.text("Ability 1 (F):", NamedTextColor.GOLD),
            Component.text("Fire a blood shot that deals", NamedTextColor.GRAY),
            Component.text("30% of target's current health", NamedTextColor.GRAY),
            Component.text("as true damage", NamedTextColor.GRAY),
            Component.text("60s cooldown", NamedTextColor.RED),
            Component.text(""),
            Component.text("Unbreakable", NamedTextColor.BLUE)
        ));

        meta.setUnbreakable(true);
        var cmd = meta.getCustomModelDataComponent();
        cmd.setStrings(java.util.List.of("labyrinth"));
        meta.setCustomModelDataComponent(cmd);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(WEAPON_KEY, PersistentDataType.STRING, getWeaponId());

        item.setItemMeta(meta);
        return item;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!isHoldingThisWeapon(player)) return;

        event.setCancelled(true);
        useAbility1(player);
    }

    // Ability 1: Shoot a blood arrow that deals 30% of target's current health as true damage
    private void useAbility1(Player player) {
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Blood Shot");
            return;
        }

        setCooldown(player, "ability1", 60_000L);

        Arrow arrow = player.launchProjectile(Arrow.class);
        arrow.setVelocity(player.getEyeLocation().getDirection().normalize().multiply(3.0));
        arrow.setShooter(player);
        arrow.setDamage(0);
        arrow.setPickupStatus(Arrow.PickupStatus.DISALLOWED);
        bloodArrows.add(arrow.getUniqueId());

        player.sendActionBar(Component.text("Blood Shot fired!", NamedTextColor.DARK_RED));
        player.playSound(player.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1f, 0.5f);

        // Red particle trail
        new BukkitRunnable() {
            @Override
            public void run() {
                if (arrow.isDead() || arrow.isOnGround()) {
                    bloodArrows.remove(arrow.getUniqueId());
                    cancel();
                    return;
                }
                arrow.getWorld().spawnParticle(Particle.DUST, arrow.getLocation(), 5, 0.1, 0.1, 0.1,
                    new Particle.DustOptions(Color.RED, 1.5f));
            }
        }.runTaskTimer(plugin, 0L, 1L);

        // Cleanup after 5 seconds
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            bloodArrows.remove(arrow.getUniqueId());
            if (!arrow.isDead()) arrow.remove();
        }, 100L);
    }

    @EventHandler
    public void onArrowHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!bloodArrows.remove(arrow.getUniqueId())) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;

        event.setCancelled(true);
        arrow.remove();

        if (!(event.getHitEntity() instanceof Player victim)) return;
        if (isTrusted(shooter, victim)) return;

        double trueDamage = victim.getHealth() * 0.3;
        double newHealth = Math.max(0, victim.getHealth() - trueDamage);
        victim.setHealth(newHealth);

        victim.getWorld().spawnParticle(Particle.DUST, victim.getLocation().add(0, 1, 0),
            15, 0.3, 0.3, 0.3, new Particle.DustOptions(Color.RED, 1.5f));

        shooter.sendActionBar(Component.text(
            "Blood Shot! " + String.format("%.1f", trueDamage / 2) + " hearts true damage!",
            NamedTextColor.DARK_RED));
        victim.sendActionBar(Component.text("Hit by Blood Shot!", NamedTextColor.RED));
        shooter.playSound(shooter.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 1f, 0.5f);
        victim.playSound(victim.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 1f);
    }
}
