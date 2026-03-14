package com.bloodsmp.items;

import com.bloodsmp.BloodSMP;
import java.util.Arrays;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class RerollItem implements Listener {

    private static NamespacedKey REROLL_KEY;
    private final BloodSMP plugin;

    public RerollItem(BloodSMP plugin) {
        this.plugin = plugin;
        REROLL_KEY = new NamespacedKey(plugin, "blood_reroll");
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        registerRecipe();
    }

    private void registerRecipe() {
        NamespacedKey recipeKey = new NamespacedKey(
            plugin,
            "blood_reroll_recipe"
        );
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, create());
        recipe.shape("DRD", "RNR", "DRD");
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('R', Material.REDSTONE_BLOCK);
        recipe.setIngredient('N', Material.NETHER_STAR);
        plugin.getServer().addRecipe(recipe);
    }

    public static ItemStack create() {
        ItemStack item = new ItemStack(Material.HEART_OF_THE_SEA);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
            Component.text("Blood Reroll", NamedTextColor.DARK_PURPLE).decorate(
                TextDecoration.BOLD
            )
        );
        meta.lore(
            Arrays.asList(
                Component.text(""),
                Component.text(
                    "A mysterious artifact that",
                    NamedTextColor.GRAY
                ),
                Component.text(
                    "can change your blood type.",
                    NamedTextColor.GRAY
                ),
                Component.text(""),
                Component.text(
                    "Right-click to reroll your",
                    NamedTextColor.YELLOW
                ),
                Component.text("blood type randomly.", NamedTextColor.YELLOW),
                Component.text(""),
                Component.text("Use with caution!", NamedTextColor.RED)
            )
        );

        meta
            .getPersistentDataContainer()
            .set(REROLL_KEY, PersistentDataType.BOOLEAN, true);

        item.setItemMeta(meta);
        return item;
    }

    public static boolean isRerollItem(ItemStack item) {
        if (
            item == null || item.getType() != Material.HEART_OF_THE_SEA
        ) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta
            .getPersistentDataContainer()
            .has(REROLL_KEY, PersistentDataType.BOOLEAN);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (!isRerollItem(item)) return;

        event.setCancelled(true);

        // Reroll blood type
        plugin.getBloodManager().assignRandomBloodType(player);

        // Remove one item
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        player.playSound(
            player.getLocation(),
            Sound.ENTITY_ENDER_DRAGON_GROWL,
            0.5f,
            1.5f
        );
        player.playSound(
            player.getLocation(),
            Sound.BLOCK_BEACON_POWER_SELECT,
            1f,
            1f
        );
    }
}
