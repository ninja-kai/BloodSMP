package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class UntrustCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public UntrustCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players!");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage(Component.text("Usage: /untrust <player>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return true;
        }

        if (!plugin.getTrustManager().isTrusted(player, target)) {
            player.sendMessage(Component.text("You don't trust " + target.getName() + "!", NamedTextColor.YELLOW));
            return true;
        }

        plugin.getTrustManager().untrust(player, target);
        player.sendMessage(Component.text("You no longer trust ", NamedTextColor.RED)
            .append(Component.text(target.getName(), NamedTextColor.YELLOW)));

        return true;
    }
}
