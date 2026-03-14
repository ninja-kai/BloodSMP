package com.bloodsmp.listeners;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

public class CooldownDisplayListener {

    private final BloodSMP plugin;
    private final NamespacedKey weaponKey;

    public CooldownDisplayListener(BloodSMP plugin) {
        this.plugin = plugin;
        this.weaponKey = new NamespacedKey(plugin, "blood_weapon");
        startDisplayTask();
    }

    private void startDisplayTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (plugin.getStunManager().isStunned(player)) continue;

                    BloodType type = plugin
                        .getBloodManager()
                        .getBloodType(player);
                    if (type == null) continue;

                    int bloodLevel = plugin
                        .getBloodManager()
                        .getBloodLevel(player);
                    String typeName = type.name().toLowerCase();

                    // Blood level display
                    TextColor typeColor = type.getColor();

                    Component bloodDisplay = Component.text(
                        type.getDisplayName(),
                        typeColor
                    ).append(
                        Component.text(
                            " " + bloodLevel,
                            bloodLevel >= 0
                                ? NamedTextColor.GREEN
                                : NamedTextColor.RED
                        )
                    );

                    // Blood type ability 1
                    String ability1Name = getAbility1Name(type);
                    String ability1Key = typeName + "_ability1";
                    long ability1Remaining = plugin
                        .getCooldownManager()
                        .getRemainingCooldown(player, ability1Key);

                    Component ability1Display;
                    if (bloodLevel < 2) {
                        ability1Display = Component.text(
                            ability1Name,
                            NamedTextColor.DARK_GRAY
                        );
                    } else if (ability1Remaining > 0) {
                        ability1Display = Component.text(
                            ability1Name + " ",
                            NamedTextColor.GRAY
                        ).append(
                            Component.text(
                                formatTime(ability1Remaining),
                                NamedTextColor.RED
                            )
                        );
                    } else {
                        ability1Display = Component.text(
                            ability1Name + " ",
                            NamedTextColor.GRAY
                        ).append(Component.text("READY", NamedTextColor.GREEN));
                    }

                    // Blood type ability 2 (ultimate)
                    String ability2Name = getAbility2Name(type);
                    String ultimateKey = typeName + "_ultimate";
                    long ultimateRemaining = plugin
                        .getCooldownManager()
                        .getRemainingCooldown(player, ultimateKey);

                    Component ability2Display;
                    if (bloodLevel < 3) {
                        ability2Display = Component.text(
                            ability2Name,
                            NamedTextColor.DARK_GRAY
                        );
                    } else if (ultimateRemaining > 0) {
                        ability2Display = Component.text(
                            ability2Name + " ",
                            NamedTextColor.GRAY
                        ).append(
                            Component.text(
                                formatTime(ultimateRemaining),
                                NamedTextColor.RED
                            )
                        );
                    } else {
                        ability2Display = Component.text(
                            ability2Name + " ",
                            NamedTextColor.GRAY
                        ).append(Component.text("READY", NamedTextColor.GREEN));
                    }

                    // Build action bar: BloodType Level | Ability1 | Ability2
                    Component actionBar = bloodDisplay
                        .append(Component.text(" | ", NamedTextColor.DARK_GRAY))
                        .append(ability1Display)
                        .append(Component.text(" | ", NamedTextColor.DARK_GRAY))
                        .append(ability2Display);

                    // Check for weapon cooldowns
                    String weaponId = getHeldWeaponId(player);
                    if (weaponId != null) {
                        String wAbility1Key = weaponId + "_ability1";
                        String wAbility2Key = weaponId + "_ability2";
                        long wA1Remaining = plugin
                            .getCooldownManager()
                            .getRemainingCooldown(player, wAbility1Key);
                        long wA2Remaining = plugin
                            .getCooldownManager()
                            .getRemainingCooldown(player, wAbility2Key);

                        if (wA1Remaining > 0 || wA2Remaining > 0) {
                            Component weaponDisplay = Component.text(
                                " | ",
                                NamedTextColor.DARK_GRAY
                            );

                            if (wA1Remaining > 0) {
                                weaponDisplay = weaponDisplay.append(
                                    Component.text(
                                        "W1 ",
                                        NamedTextColor.DARK_RED
                                    ).append(
                                        Component.text(
                                            formatTime(wA1Remaining),
                                            NamedTextColor.RED
                                        )
                                    )
                                );
                            }
                            if (wA2Remaining > 0) {
                                if (wA1Remaining > 0) {
                                    weaponDisplay = weaponDisplay.append(
                                        Component.text(
                                            " ",
                                            NamedTextColor.DARK_GRAY
                                        )
                                    );
                                }
                                weaponDisplay = weaponDisplay.append(
                                    Component.text(
                                        "W2 ",
                                        NamedTextColor.DARK_RED
                                    ).append(
                                        Component.text(
                                            formatTime(wA2Remaining),
                                            NamedTextColor.RED
                                        )
                                    )
                                );
                            }

                            actionBar = actionBar.append(weaponDisplay);
                        }
                    }

                    player.sendActionBar(actionBar);
                }
            }
        }
            .runTaskTimer(plugin, 10L, 4L);
    }

    private String getHeldWeaponId(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta
            .getPersistentDataContainer()
            .get(weaponKey, PersistentDataType.STRING);
    }

    private String getAbility1Name(BloodType type) {
        return switch (type) {
            case BLACK -> "Shadow Summon";
            case WHITE -> "Stun";
            case RED -> "Blood Shots";
            case BLUE -> "Frame Dash";
            case GREEN -> "Vine Whip";
            case PURPLE -> "Phase Strike";
            case SPECTRAL -> "Boosted Volume";
        };
    }

    private String getAbility2Name(BloodType type) {
        return switch (type) {
            case BLACK -> "Domain";
            case WHITE -> "Final Shield";
            case RED -> "Blood Rage";
            case BLUE -> "Jackpot";
            case GREEN -> "Earth's Defense";
            case PURPLE -> "Void Vortex";
            case SPECTRAL -> "Mixed Blood";
        };
    }

    private String formatTime(long millis) {
        double seconds = millis / 1000.0;
        return String.format("%.1fs", seconds);
    }
}
