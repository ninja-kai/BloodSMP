package com.bloodsmp.listeners;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.items.BloodBottleItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class CombatListener implements Listener {

    private final BloodSMP plugin;

    public CombatListener(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        // Victim loses 1 blood
        plugin.getBloodManager().removeBlood(victim, 1);

        // Killer gains 1 blood
        if (killer != null && !killer.equals(victim)) {
            plugin.getBloodManager().addBlood(killer, 1);

            // If victim has -3 blood or less, drop blood bottle on kill
            if (plugin.getConfigManager().isBloodDropsAtPlus3()) {
                int victimBlood = plugin
                    .getBloodManager()
                    .getBloodLevel(victim);
                if (victimBlood < -3) {
                    // Drop a blood bottle at victim's location
                    victim
                        .getWorld()
                        .dropItemNaturally(
                            victim.getLocation(),
                            BloodBottleItem.create(1)
                        );

                    killer.sendMessage(
                        Component.text(
                            "A blood bottle dropped from your kill!",
                            NamedTextColor.DARK_RED
                        )
                    );
                    killer.playSound(
                        killer.getLocation(),
                        Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                        0.5f,
                        0.5f
                    );
                }
            }
        }
    }
}
