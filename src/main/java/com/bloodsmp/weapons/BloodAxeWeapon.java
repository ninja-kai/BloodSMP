package com.bloodsmp.weapons;

import com.bloodsmp.BloodSMP;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class BloodAxeWeapon extends BaseBloodWeapon {

    private final Set<UUID> healthSwapPrimed = new HashSet<>();
    private final Map<UUID, Integer> healHitsRemaining = new HashMap<>();
    private final NamespacedKey victimModifierKey;
    private final NamespacedKey attackerModifierKey;

    public BloodAxeWeapon(BloodSMP plugin) {
        super(plugin);
        victimModifierKey = new NamespacedKey(plugin, "blood_axe_victim_health");
        attackerModifierKey = new NamespacedKey(plugin, "blood_axe_attacker_health");
    }

    @Override
    public String getWeaponId() {
        return "blood_axe";
    }

    @Override
    public String getWeaponName() {
        return "Blood Axe";
    }

    @Override
    public Material getBaseMaterial() {
        return Material.NETHERITE_AXE;
    }

    @Override
    public ItemStack createWeapon() {
        ItemStack item = new ItemStack(getBaseMaterial());
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(getWeaponName(), NamedTextColor.DARK_RED).decorate(TextDecoration.BOLD));
        meta.lore(Arrays.asList(
            Component.text(""),
            Component.text("An axe thirsting for blood.", NamedTextColor.GRAY),
            Component.text(""),
            Component.text("Ability 1 (F):", NamedTextColor.GOLD),
            Component.text("Next hit: target = 8 max hearts", NamedTextColor.GRAY),
            Component.text("You = 12 max hearts (15s)", NamedTextColor.GRAY),
            Component.text("60s cooldown", NamedTextColor.RED),
            Component.text(""),
            Component.text("Ability 2 (Shift+F):", NamedTextColor.GOLD),
            Component.text("Next 5 hits grant random healing", NamedTextColor.GRAY),
            Component.text("90s cooldown", NamedTextColor.RED),
            Component.text(""),
            Component.text("Unbreakable", NamedTextColor.BLUE)
        ));

        meta.setUnbreakable(true);
        var cmd = meta.getCustomModelDataComponent();
        cmd.setStrings(java.util.List.of("axe_ruby"));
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

    // Ability 1: Next hit sets opponent to 8 max hearts, user to 12 max hearts for 15s
    private void useAbility1(Player player) {
        if (isOnCooldown(player, "ability1")) {
            sendCooldownMessage(player, "Health Swap");
            return;
        }

        if (healthSwapPrimed.contains(player.getUniqueId())) {
            player.sendActionBar(Component.text("Already primed!", NamedTextColor.YELLOW));
            return;
        }

        healthSwapPrimed.add(player.getUniqueId());
        player.sendActionBar(Component.text("Health Swap primed! Hit a target!", NamedTextColor.DARK_RED));
        player.playSound(player.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 0.5f, 1.5f);

        // Expire after 10 seconds
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (healthSwapPrimed.remove(player.getUniqueId())) {
                player.sendActionBar(Component.text("Health Swap expired", NamedTextColor.GRAY));
            }
        }, 200L);
    }

    // Ability 2: Next 5 hits grant random heal effect
    private void useAbility2(Player player) {
        if (isOnCooldown(player, "ability2")) {
            sendCooldownMessage(player, "Blood Harvest");
            return;
        }

        setCooldown(player, "ability2", 90_000L);
        healHitsRemaining.put(player.getUniqueId(), 5);

        player.sendActionBar(Component.text("Blood Harvest! 5 healing hits ready!", NamedTextColor.DARK_RED));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 0.5f, 1f);
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!isHoldingThisWeapon(attacker)) return;
        if (isTrusted(attacker, victim)) return;

        UUID uuid = attacker.getUniqueId();

        // Health Swap trigger
        if (healthSwapPrimed.remove(uuid)) {
            setCooldown(attacker, "ability1", 60_000L);

            // Reduce victim's max health to 16 (8 hearts)
            AttributeInstance victimHealth = victim.getAttribute(Attribute.MAX_HEALTH);
            double victimBase = victimHealth.getBaseValue();
            AttributeModifier victimMod = new AttributeModifier(victimModifierKey, -(victimBase - 16), AttributeModifier.Operation.ADD_NUMBER);
            victimHealth.addModifier(victimMod);
            if (victim.getHealth() > 16) victim.setHealth(16);

            // Increase attacker's max health to 24 (12 hearts)
            AttributeInstance attackerHealth = attacker.getAttribute(Attribute.MAX_HEALTH);
            double attackerBase = attackerHealth.getBaseValue();
            AttributeModifier attackerMod = new AttributeModifier(attackerModifierKey, 24 - attackerBase, AttributeModifier.Operation.ADD_NUMBER);
            attackerHealth.addModifier(attackerMod);

            attacker.sendActionBar(Component.text("Health Swap! You: 12 hearts, Target: 8 hearts!", NamedTextColor.DARK_RED));
            victim.sendActionBar(Component.text("Max health reduced to 8 hearts!", NamedTextColor.RED));
            attacker.playSound(attacker.getLocation(), Sound.ENTITY_WITHER_HURT, 0.5f, 1.5f);

            // Revert after 15 seconds
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (victim.isOnline()) {
                        victimHealth.removeModifier(victimMod);
                        victim.sendActionBar(Component.text("Health restored!", NamedTextColor.GREEN));
                    }
                    if (attacker.isOnline()) {
                        attackerHealth.removeModifier(attackerMod);
                        if (attacker.getHealth() > attackerHealth.getValue()) {
                            attacker.setHealth(attackerHealth.getValue());
                        }
                        attacker.sendActionBar(Component.text("Health Swap ended", NamedTextColor.GRAY));
                    }
                }
            }.runTaskLater(plugin, 300L);
        }

        // Blood Harvest trigger
        Integer hitsLeft = healHitsRemaining.get(uuid);
        if (hitsLeft != null && hitsLeft > 0) {
            int remaining = hitsLeft - 1;
            if (remaining <= 0) {
                healHitsRemaining.remove(uuid);
            } else {
                healHitsRemaining.put(uuid, remaining);
            }

            int roll = (int) (Math.random() * 3);
            switch (roll) {
                case 0 -> {
                    attacker.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 0));
                    attacker.sendActionBar(Component.text("Regen! (" + (remaining) + " hits left)", NamedTextColor.GREEN));
                }
                case 1 -> {
                    attacker.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 0));
                    attacker.sendActionBar(Component.text("Absorption! (" + (remaining) + " hits left)", NamedTextColor.GOLD));
                }
                case 2 -> {
                    attacker.addPotionEffect(new PotionEffect(PotionEffectType.INSTANT_HEALTH, 1, 0));
                    attacker.sendActionBar(Component.text("Instant Health! (" + (remaining) + " hits left)", NamedTextColor.RED));
                }
            }
            attacker.playSound(attacker.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.5f);
        }
    }
}
