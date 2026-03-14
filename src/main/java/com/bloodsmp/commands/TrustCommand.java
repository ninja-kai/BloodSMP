package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TrustCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public TrustCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players!");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage(Component.text("Usage: /trust <player>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return true;
        }

        if (target.equals(player)) {
            player.sendMessage(Component.text("You can't trust yourself!", NamedTextColor.RED));
            return true;
        }

        if (plugin.getTrustManager().isTrusted(player, target)) {
            player.sendMessage(Component.text("You already trust " + target.getName() + "!", NamedTextColor.YELLOW));
            return true;
        }

        plugin.getTrustManager().trust(player, target);
        player.sendMessage(Component.text("You now trust ", NamedTextColor.GREEN)
            .append(Component.text(target.getName(), NamedTextColor.YELLOW)));
        target.sendMessage(Component.text(player.getName(), NamedTextColor.YELLOW)
            .append(Component.text(" now trusts you!", NamedTextColor.GREEN)));

        return true;
    }
}
