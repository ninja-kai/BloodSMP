package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class TrustListCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public TrustListCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players!");
            return true;
        }

        List<String> trusted = plugin.getTrustManager().getTrustedPlayerNames(player);

        if (trusted.isEmpty()) {
            player.sendMessage(Component.text("You don't trust anyone!", NamedTextColor.YELLOW));
            return true;
        }

        player.sendMessage(Component.text("Trusted Players:", NamedTextColor.GREEN));
        for (String name : trusted) {
            player.sendMessage(Component.text("  - " + name, NamedTextColor.GRAY));
        }

        return true;
    }
}
