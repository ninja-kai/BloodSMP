package com.bloodsmp.managers;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.weapons.BloodMaceWeapon;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Manages the Last Immortal system.
 * When only one player remains alive, they receive a Blood Mace.
 */
public class LastImmortalManager implements Listener {

    private final BloodSMP plugin;
    private final Set<UUID> activePlayers = new HashSet<>();
    private UUID currentImmortal = null;
    private boolean gameActive = false;

    public LastImmortalManager(BloodSMP plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /**
     * Start the Last Immortal game with all online players
     */
    public void startGame() {
        if (!plugin.getConfigManager().isLastImmortalEnabled()) {
            return;
        }

        activePlayers.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            activePlayers.add(player.getUniqueId());
        }

        currentImmortal = null;
        gameActive = true;

        Bukkit.broadcast(
            Component.text(
                "Last Immortal has begun! ",
                NamedTextColor.GOLD
            ).append(
                Component.text(
                    activePlayers.size() + " players remain.",
                    NamedTextColor.YELLOW
                )
            )
        );

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(
                p.getLocation(),
                Sound.ENTITY_ENDER_DRAGON_GROWL,
                0.5f,
                1f
            );
        }
    }

    /**
     * End the game and remove immortal status
     */
    public void endGame() {
        gameActive = false;
        activePlayers.clear();

        if (currentImmortal != null) {
            Player immortal = Bukkit.getPlayer(currentImmortal);
            if (immortal != null) {
                immortal.sendMessage(
                    Component.text(
                        "The Last Immortal game has ended.",
                        NamedTextColor.GRAY
                    )
                );
            }
        }
        currentImmortal = null;

        Bukkit.broadcast(
            Component.text("Last Immortal game has ended.", NamedTextColor.GRAY)
        );
    }

    /**
     * Check if a player is the current immortal
     */
    public boolean isImmortal(Player player) {
        return (
            currentImmortal != null &&
            currentImmortal.equals(player.getUniqueId())
        );
    }

    /**
     * Revoke immortal status from a player
     */
    public void revokeImmortal(Player player) {
        if (
            currentImmortal != null &&
            currentImmortal.equals(player.getUniqueId())
        ) {
            currentImmortal = null;
            player.sendMessage(
                Component.text(
                    "Your Immortal status has been revoked!",
                    NamedTextColor.RED
                )
            );
            Bukkit.broadcast(
                Component.text(
                    player.getName() + "'s Immortal status has been revoked!",
                    NamedTextColor.YELLOW
                )
            );
        }
    }

    /**
     * Set a player as the immortal
     */
    public void setImmortal(Player player) {
        currentImmortal = player.getUniqueId();
        giveImmortalRewards(player);
    }

    /**
     * Get the current immortal player
     */
    public Player getCurrentImmortal() {
        if (currentImmortal == null) return null;
        return Bukkit.getPlayer(currentImmortal);
    }

    /**
     * Check if the game is currently active
     */
    public boolean isGameActive() {
        return gameActive;
    }

    /**
     * Get number of players remaining
     */
    public int getPlayersRemaining() {
        return activePlayers.size();
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!gameActive) return;
        if (!plugin.getConfigManager().isLastImmortalEnabled()) return;

        Player victim = event.getEntity();

        // Remove from active players
        if (activePlayers.remove(victim.getUniqueId())) {
            // Announce remaining players
            Bukkit.broadcast(
                Component.text(
                    victim.getName() + " has fallen! ",
                    NamedTextColor.RED
                ).append(
                    Component.text(
                        activePlayers.size() + " players remain.",
                        NamedTextColor.YELLOW
                    )
                )
            );

            // Check if only one player remains
            if (activePlayers.size() == 1) {
                UUID winnerId = activePlayers.iterator().next();
                Player winner = Bukkit.getPlayer(winnerId);

                if (winner != null) {
                    currentImmortal = winnerId;
                    giveImmortalRewards(winner);

                    Bukkit.broadcast(Component.text(""));
                    Bukkit.broadcast(
                        Component.text("★ ", NamedTextColor.GOLD)
                            .append(
                                Component.text(
                                    winner.getName(),
                                    NamedTextColor.YELLOW
                                ).decorate(TextDecoration.BOLD)
                            )
                            .append(
                                Component.text(
                                    " is the LAST IMMORTAL! ★",
                                    NamedTextColor.GOLD
                                )
                            )
                    );
                    Bukkit.broadcast(Component.text(""));

                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.playSound(
                            p.getLocation(),
                            Sound.UI_TOAST_CHALLENGE_COMPLETE,
                            1f,
                            1f
                        );
                    }
                }

                gameActive = false;
            }
        }
    }

    private void giveImmortalRewards(Player player) {
        // Give Blood Mace
        BloodMaceWeapon maceWeapon = new BloodMaceWeapon(plugin);
        ItemStack mace = maceWeapon.createWeapon();
        player.getInventory().addItem(mace);

        player.sendMessage(Component.text(""));
        player.sendMessage(
            Component.text("You have received the ", NamedTextColor.GOLD)
                .append(
                    Component.text(
                        "Blood Mace",
                        NamedTextColor.DARK_RED
                    ).decorate(TextDecoration.BOLD)
                )
                .append(Component.text("!", NamedTextColor.GOLD))
        );
        player.sendMessage(Component.text(""));

        player.playSound(player.getLocation(), Sound.ITEM_TOTEM_USE, 1f, 1f);
    }

    private ItemStack createMythicMace() {
        String maceName = plugin.getConfigManager().getLastImmortalMaceName();

        ItemStack mace = new ItemStack(Material.MACE);
        ItemMeta meta = mace.getItemMeta();

        meta.displayName(
            Component.text(maceName, NamedTextColor.LIGHT_PURPLE)
                .decorate(TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false)
        );

        meta.lore(
            Arrays.asList(
                Component.text(""),
                Component.text(
                    "Awarded to the Last Immortal",
                    NamedTextColor.GRAY
                ).decoration(TextDecoration.ITALIC, false),
                Component.text(
                    "standing in battle.",
                    NamedTextColor.GRAY
                ).decoration(TextDecoration.ITALIC, false),
                Component.text(""),
                Component.text(
                    "A symbol of ultimate victory.",
                    NamedTextColor.GOLD
                ).decoration(TextDecoration.ITALIC, false)
            )
        );

        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
        meta.addEnchant(Enchantment.KNOCKBACK, 2, true);
        meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
        meta.addEnchant(Enchantment.LOOTING, 3, true);

        mace.setItemMeta(meta);
        return mace;
    }

    /**
     * Manually add a player to the active game
     */
    public void addPlayer(Player player) {
        activePlayers.add(player.getUniqueId());
    }

    /**
     * Manually remove a player from the active game
     */
    public void removePlayer(Player player) {
        activePlayers.remove(player.getUniqueId());
    }
}
