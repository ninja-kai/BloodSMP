package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.blood.BloodType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.stream.Collectors;

public class SetBloodTypeCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public SetBloodTypeCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bloodsmp.admin")) {
            sender.sendMessage(Component.text("No permission!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            String types = Arrays.stream(BloodType.values())
                .map(Enum::name)
                .collect(Collectors.joining(", "));
            sender.sendMessage(Component.text("Usage: /setbloodtype <player> <type>", NamedTextColor.RED));
            sender.sendMessage(Component.text("Types: " + types, NamedTextColor.GRAY));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return true;
        }

        BloodType type;
        try {
            type = BloodType.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            String types = Arrays.stream(BloodType.values())
                .map(Enum::name)
                .collect(Collectors.joining(", "));
            sender.sendMessage(Component.text("Invalid blood type! Options: " + types, NamedTextColor.RED));
            return true;
        }

        plugin.getBloodManager().setBloodType(target, type);
        sender.sendMessage(Component.text("Set " + target.getName() + "'s blood type to " + type.getDisplayName(), NamedTextColor.GREEN));
        target.sendMessage(Component.text("Your blood type has been changed to ", NamedTextColor.YELLOW)
            .append(Component.text(type.getDisplayName(), type.getColor())));

        return true;
    }
}
