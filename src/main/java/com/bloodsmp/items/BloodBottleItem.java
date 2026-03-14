package com.bloodsmp.items;

import com.bloodsmp.BloodSMP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;

public class BloodBottleItem implements Listener {

    private static NamespacedKey BLOOD_AMOUNT_KEY;

    public BloodBottleItem(BloodSMP plugin) {
        BLOOD_AMOUNT_KEY = new NamespacedKey(plugin, "blood_amount");
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        registerRecipe(plugin);
    }

    private void registerRecipe(BloodSMP plugin) {
        NamespacedKey recipeKey = new NamespacedKey(plugin, "blood_bottle_recipe");
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, create(1));
        recipe.shape("IDI", "RDR", "IDI");
        recipe.setIngredient('I', Material.IRON_BLOCK);
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('R', Material.REDSTONE_BLOCK);
        plugin.getServer().addRecipe(recipe);
    }

    public static ItemStack create(int amount) {
        ItemStack item = new ItemStack(Material.POTION);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text("Blood Bottle", NamedTextColor.DARK_RED).decorate(TextDecoration.BOLD));
        meta.lore(Arrays.asList(
            Component.text(""),
            Component.text("Contains: ", NamedTextColor.GRAY)
                .append(Component.text(amount + " Blood", NamedTextColor.RED)),
            Component.text(""),
            Component.text("Right-click to consume", NamedTextColor.YELLOW)
        ));

        meta.getPersistentDataContainer().set(BLOOD_AMOUNT_KEY, PersistentDataType.INTEGER, amount);

        item.setItemMeta(meta);
        return item;
    }

    public static boolean isBloodBottle(ItemStack item) {
        if (item == null || item.getType() != Material.POTION) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().has(BLOOD_AMOUNT_KEY, PersistentDataType.INTEGER);
    }

    public static int getBloodAmount(ItemStack item) {
        if (!isBloodBottle(item)) return 0;
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().getOrDefault(BLOOD_AMOUNT_KEY, PersistentDataType.INTEGER, 0);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (!isBloodBottle(item)) return;

        event.setCancelled(true);

        int amount = getBloodAmount(item);
        BloodSMP.getInstance().getBloodManager().addBlood(player, amount);

        // Remove one item
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        player.sendMessage(Component.text("You consumed the blood bottle!", NamedTextColor.RED));
    }
}
