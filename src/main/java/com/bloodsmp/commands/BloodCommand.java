package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BloodCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public BloodCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players!");
            return true;
        }

        BloodType type = plugin.getBloodManager().getBloodType(player);
        int level = plugin.getBloodManager().getBloodLevel(player);

        if (type == null) {
            player.sendMessage(Component.text("You don't have a blood type yet!", NamedTextColor.RED));
            return true;
        }

        player.sendMessage(Component.text(""));
        player.sendMessage(Component.text("=== Your Blood Status ===", NamedTextColor.DARK_RED).decorate(TextDecoration.BOLD));
        player.sendMessage(Component.text("Blood Type: ", NamedTextColor.GRAY)
            .append(Component.text(type.getDisplayName(), type.getColor()).decorate(TextDecoration.BOLD)));
        player.sendMessage(Component.text("Blood Level: ", NamedTextColor.GRAY)
            .append(Component.text(level, NamedTextColor.RED)));
        player.sendMessage(Component.text(""));

        // Show unlocked abilities
        player.sendMessage(Component.text("Abilities:", NamedTextColor.GOLD));

        boolean hasPassive = plugin.getBloodManager().hasPassive(player);
        boolean hasAbility1 = plugin.getBloodManager().hasAbility1(player);
        boolean hasUltimate = plugin.getBloodManager().hasUltimate(player);

        player.sendMessage(Component.text("  Passive: ", NamedTextColor.GRAY)
            .append(hasPassive
                ? Component.text("UNLOCKED", NamedTextColor.GREEN)
                : Component.text("Locked (Need +1 blood)", NamedTextColor.RED)));

        player.sendMessage(Component.text("  Ability 1: ", NamedTextColor.GRAY)
            .append(hasAbility1
                ? Component.text("UNLOCKED ", NamedTextColor.GREEN).append(Component.text("(Shift+LMB)", NamedTextColor.YELLOW))
                : Component.text("Locked (Need +2 blood)", NamedTextColor.RED)));

        player.sendMessage(Component.text("  Ultimate: ", NamedTextColor.GRAY)
            .append(hasUltimate
                ? Component.text("UNLOCKED ", NamedTextColor.GREEN).append(Component.text("(Shift+RMB)", NamedTextColor.YELLOW))
                : Component.text("Locked (Need +3 blood)", NamedTextColor.RED)));

        player.sendMessage(Component.text(""));

        return true;
    }
}
