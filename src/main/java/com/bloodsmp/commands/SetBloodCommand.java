package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetBloodCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public SetBloodCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bloodsmp.admin")) {
            sender.sendMessage(Component.text("No permission!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /setblood <player> <amount>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Invalid amount!", NamedTextColor.RED));
            return true;
        }

        plugin.getBloodManager().setBloodLevel(target, amount);
        sender.sendMessage(Component.text("Set " + target.getName() + "'s blood level to " + amount, NamedTextColor.GREEN));
        target.sendMessage(Component.text("Your blood level has been set to " + amount, NamedTextColor.YELLOW));

        return true;
    }
}
