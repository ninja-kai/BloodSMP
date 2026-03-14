package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ImmortalCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public ImmortalCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bloodsmp.immortal")) {
            sender.sendMessage(Component.text("You don't have permission to use this command.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "start" -> {
                plugin.getLastImmortalManager().startGame();
                sender.sendMessage(Component.text("Last Immortal game started!", NamedTextColor.GREEN));
            }
            case "end" -> {
                plugin.getLastImmortalManager().endGame();
                sender.sendMessage(Component.text("Last Immortal game ended!", NamedTextColor.GREEN));
            }
            case "revoke" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /immortal revoke <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
                    return true;
                }
                plugin.getLastImmortalManager().revokeImmortal(target);
                sender.sendMessage(Component.text("Revoked immortal status from " + target.getName(), NamedTextColor.GREEN));
            }
            case "set" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /immortal set <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
                    return true;
                }
                plugin.getLastImmortalManager().setImmortal(target);
                sender.sendMessage(Component.text("Set " + target.getName() + " as the Immortal!", NamedTextColor.GREEN));
            }
            case "status" -> {
                Player immortal = plugin.getLastImmortalManager().getCurrentImmortal();
                boolean active = plugin.getLastImmortalManager().isGameActive();
                int remaining = plugin.getLastImmortalManager().getPlayersRemaining();

                sender.sendMessage(Component.text("=== Last Immortal Status ===", NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Game Active: ", NamedTextColor.YELLOW)
                    .append(Component.text(active ? "Yes" : "No", active ? NamedTextColor.GREEN : NamedTextColor.RED)));
                sender.sendMessage(Component.text("Players Remaining: ", NamedTextColor.YELLOW)
                    .append(Component.text(String.valueOf(remaining), NamedTextColor.WHITE)));
                sender.sendMessage(Component.text("Current Immortal: ", NamedTextColor.YELLOW)
                    .append(Component.text(immortal != null ? immortal.getName() : "None", NamedTextColor.WHITE)));
            }
            case "add" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /immortal add <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
                    return true;
                }
                plugin.getLastImmortalManager().addPlayer(target);
                sender.sendMessage(Component.text("Added " + target.getName() + " to the game!", NamedTextColor.GREEN));
            }
            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /immortal remove <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
                    return true;
                }
                plugin.getLastImmortalManager().removePlayer(target);
                sender.sendMessage(Component.text("Removed " + target.getName() + " from the game!", NamedTextColor.GREEN));
            }
            default -> sendUsage(sender);
        }

        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(Component.text("=== Last Immortal Commands ===", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/immortal start", NamedTextColor.YELLOW).append(Component.text(" - Start the game", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/immortal end", NamedTextColor.YELLOW).append(Component.text(" - End the game", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/immortal status", NamedTextColor.YELLOW).append(Component.text(" - View game status", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/immortal set <player>", NamedTextColor.YELLOW).append(Component.text(" - Set a player as immortal", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/immortal revoke <player>", NamedTextColor.YELLOW).append(Component.text(" - Revoke immortal status", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/immortal add <player>", NamedTextColor.YELLOW).append(Component.text(" - Add player to game", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/immortal remove <player>", NamedTextColor.YELLOW).append(Component.text(" - Remove player from game", NamedTextColor.GRAY)));
    }
}
