package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.items.RerollItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GiveRerollCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public GiveRerollCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bloodsmp.admin")) {
            sender.sendMessage(Component.text("No permission!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(Component.text("Usage: /givereroll <player>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return true;
        }

        target.getInventory().addItem(RerollItem.create());
        sender.sendMessage(Component.text("Gave " + target.getName() + " a Blood Reroll item!", NamedTextColor.GREEN));
        target.sendMessage(Component.text("You received a Blood Reroll item!", NamedTextColor.DARK_PURPLE));

        return true;
    }
}
