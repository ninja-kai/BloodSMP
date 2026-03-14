package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class ControlsCommand implements CommandExecutor {

    public ControlsCommand(BloodSMP plugin) {}

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        return true;
    }
}
