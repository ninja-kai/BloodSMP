package com.bloodsmp.managers;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Handles triggering abilities from command controls.
 * Each blood type and weapon registers their ability methods here.
 */
public class AbilityTrigger {

    private final BloodSMP plugin;

    // Maps blood type to ability functions
    private final Map<BloodType, Consumer<Player>> bloodAbility1Map = new HashMap<>();
    private final Map<BloodType, Consumer<Player>> bloodAbility2Map = new HashMap<>();

    // Tracks players who requested ability trigger via command
    private final Map<UUID, Long> ability1Requests = new HashMap<>();
    private final Map<UUID, Long> ability2Requests = new HashMap<>();

    public AbilityTrigger(BloodSMP plugin) {
        this.plugin = plugin;
    }

    public void registerBloodAbility1(BloodType type, Consumer<Player> ability) {
        bloodAbility1Map.put(type, ability);
    }

    public void registerBloodAbility2(BloodType type, Consumer<Player> ability) {
        bloodAbility2Map.put(type, ability);
    }

    public void triggerAbility1(Player player) {
        BloodType type = plugin.getBloodManager().getBloodType(player);
        if (type == null) {
            player.sendMessage(Component.text("You don't have a blood type!", NamedTextColor.RED));
            return;
        }

        Consumer<Player> ability = bloodAbility1Map.get(type);
        if (ability != null) {
            ability.accept(player);
        } else {
            // Mark as requested - blood type listener will pick it up
            ability1Requests.put(player.getUniqueId(), System.currentTimeMillis());
            player.sendMessage(Component.text("Ability 1 activated!", NamedTextColor.GREEN));
        }
    }

    public void triggerAbility2(Player player) {
        BloodType type = plugin.getBloodManager().getBloodType(player);
        if (type == null) {
            player.sendMessage(Component.text("You don't have a blood type!", NamedTextColor.RED));
            return;
        }

        Consumer<Player> ability = bloodAbility2Map.get(type);
        if (ability != null) {
            ability.accept(player);
        } else {
            // Mark as requested - blood type listener will pick it up
            ability2Requests.put(player.getUniqueId(), System.currentTimeMillis());
            player.sendMessage(Component.text("Ability 2 activated!", NamedTextColor.GREEN));
        }
    }

    /**
     * Check if player has a pending ability 1 request (for command controls)
     */
    public boolean hasAbility1Request(Player player) {
        Long requestTime = ability1Requests.get(player.getUniqueId());
        if (requestTime == null) return false;

        // Request expires after 500ms
        if (System.currentTimeMillis() - requestTime > 500) {
            ability1Requests.remove(player.getUniqueId());
            return false;
        }

        return true;
    }

    /**
     * Check if player has a pending ability 2 request (for command controls)
     */
    public boolean hasAbility2Request(Player player) {
        Long requestTime = ability2Requests.get(player.getUniqueId());
        if (requestTime == null) return false;

        // Request expires after 500ms
        if (System.currentTimeMillis() - requestTime > 500) {
            ability2Requests.remove(player.getUniqueId());
            return false;
        }

        return true;
    }

    public void clearAbility1Request(Player player) {
        ability1Requests.remove(player.getUniqueId());
    }

    public void clearAbility2Request(Player player) {
        ability2Requests.remove(player.getUniqueId());
    }
}
