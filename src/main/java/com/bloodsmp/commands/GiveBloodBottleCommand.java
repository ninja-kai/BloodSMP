package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.items.BloodBottleItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GiveBloodBottleCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public GiveBloodBottleCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bloodsmp.admin")) {
            sender.sendMessage(Component.text("No permission!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(Component.text("Usage: /givebloodbottle <player> [amount]", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return true;
        }

        int amount = 1;
        if (args.length >= 2) {
            try {
                amount = Integer.parseInt(args[1]);
                if (amount < 1) amount = 1;
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid amount!", NamedTextColor.RED));
                return true;
            }
        }

        target.getInventory().addItem(BloodBottleItem.create(amount));
        sender.sendMessage(Component.text("Gave " + target.getName() + " a Blood Bottle (" + amount + " blood)!", NamedTextColor.GREEN));
        target.sendMessage(Component.text("You received a Blood Bottle!", NamedTextColor.DARK_RED));

        return true;
    }
}
