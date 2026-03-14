package com.bloodsmp.weapons;

import com.bloodsmp.BloodSMP;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public class BloodBladeWeapon extends BaseBloodWeapon {

    private final Set<UUID> armorShredPrimed = new HashSet<>();
    private final NamespacedKey armorModKey;

    public BloodBladeWeapon(BloodSMP plugin) {
        super(plugin);
        armorModKey = new NamespacedKey(plugin, "blood_blade_armor_shred");
    }

    @Override
    public String getWeaponId() {
        return "blood_blade";
    }

    @Override
    public String getWeaponName() {
        return "Blood Blade";
    }

    @Override
    public Material getBaseMaterial() {
        return Material.NETHERITE_SWORD;
    }

    @Override
    public ItemStack createWeapon() {
        ItemStack item = new ItemStack(getBaseMaterial());
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(getWeaponName(), NamedTextColor.DARK_RED).decorate(TextDecoration.BOLD));
        meta.lore(Arrays.asList(
            Component.text(""),
            Component.text("A blade forged in blood.", NamedTextColor.GRAY),
            Component.text(""),
            Component.text("Ability 1 (F):", NamedTextColor.GOLD),
            Component.text("Pull target you're looking at", NamedTextColor.GRAY),
            Component.text("toward you (15 block range)", NamedTextColor.GRAY),
            Component.text("30s cooldown", NamedTextColor.RED),
            Component.text(""),
            Component.text("Ability 2 (Shift+F):", NamedTextColor.GOLD),
            Component.text("Next hit ignores 35% of armor", NamedTextColor.GRAY),
            Component.text("60s cooldown", NamedTextColor.RED),
            Component.text(""),
            Component.text("Unbreakable", NamedTextColor.BLUE)
        ));

        meta.setUnbreakable(true);
        var cmd = meta.getCustomModelDataComponent();
        cmd.setStrings(java.util.List.of("riversofblood"));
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

        if (player.isSneaking()) {
            useAbility2(player);
        } else {
            useAbility1(player);
        }
    }

    // Ability 1: Pull target toward you via ray trace
    private void useAbility1(Player player) {
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Blood Pull");
            return;
        }

        RayTraceResult result = player.getWorld().rayTraceEntities(
            player.getEyeLocation(), player.getEyeLocation().getDirection(),
            15, 1.0, entity -> entity instanceof Player && !entity.equals(player)
        );

        if (result == null || !(result.getHitEntity() instanceof Player target)) {
            player.sendActionBar(Component.text("No target in sight!", NamedTextColor.RED));
            return;
        }

        if (isTrusted(player, target)) {
            player.sendActionBar(Component.text("Can't pull trusted players!", NamedTextColor.RED));
            return;
        }

        setCooldown(player, "ability1", 30_000L);

        Vector direction = player.getLocation().toVector()
            .subtract(target.getLocation().toVector()).normalize();
        target.setVelocity(direction.multiply(1.5).setY(0.3));

        player.sendActionBar(Component.text("Pulled " + target.getName() + "!", NamedTextColor.DARK_RED));
        target.sendActionBar(Component.text("Pulled by Blood Blade!", NamedTextColor.DARK_RED));
        player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 0.5f);
        target.playSound(target.getLocation(), Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 1f, 0.5f);
    }

    // Ability 2: Next hit ignores 35% of armor
    private void useAbility2(Player player) {
        if (isOnCooldown(player, "ability2")) {
            sendCooldownMessage(player, "Armor Shred");
            return;
        }

        if (armorShredPrimed.contains(player.getUniqueId())) {
            player.sendActionBar(Component.text("Armor Shred already primed!", NamedTextColor.YELLOW));
            return;
        }

        armorShredPrimed.add(player.getUniqueId());
        player.sendActionBar(Component.text("Armor Shred primed! Next hit ignores 35% armor!", NamedTextColor.DARK_RED));
        player.playSound(player.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 0.5f, 1.5f);

        // Expire after 10 seconds
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (armorShredPrimed.remove(player.getUniqueId())) {
                player.sendActionBar(Component.text("Armor Shred expired", NamedTextColor.GRAY));
            }
        }, 200L);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!isHoldingThisWeapon(attacker)) return;
        if (!armorShredPrimed.remove(attacker.getUniqueId())) return;
        if (isTrusted(attacker, victim)) return;

        setCooldown(attacker, "ability2", 60_000L);

        AttributeInstance armorAttr = victim.getAttribute(Attribute.ARMOR);
        if (armorAttr == null) return;

        double currentArmor = armorAttr.getValue();
        double reduction = currentArmor * 0.35;

        AttributeModifier shredMod = new AttributeModifier(armorModKey, -reduction, AttributeModifier.Operation.ADD_NUMBER);
        armorAttr.addModifier(shredMod);

        // Remove the modifier after this tick so it only applies to this hit
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            armorAttr.removeModifier(shredMod);
        }, 1L);

        attacker.sendActionBar(Component.text("Armor Shred! -35% armor!", NamedTextColor.DARK_RED));
        victim.sendActionBar(Component.text("Armor pierced!", NamedTextColor.RED));
        attacker.playSound(attacker.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 0.5f, 0.8f);
    }
}
