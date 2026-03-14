package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class Ability2Command implements CommandExecutor {

    private final BloodSMP plugin;

    public Ability2Command(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        plugin.getAbilityTrigger().triggerAbility2(player);

        return true;
    }
}
