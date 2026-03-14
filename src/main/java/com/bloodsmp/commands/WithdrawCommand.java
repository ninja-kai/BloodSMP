package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.items.BloodBottleItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class WithdrawCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public WithdrawCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players!");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage(Component.text("Usage: /withdraw <amount>", NamedTextColor.RED));
            player.sendMessage(Component.text("Max withdraw: " + plugin.getBloodManager().getMaxWithdraw(player), NamedTextColor.GRAY));
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            player.sendMessage(Component.text("Invalid amount!", NamedTextColor.RED));
            return true;
        }

        if (amount <= 0) {
            player.sendMessage(Component.text("Amount must be positive!", NamedTextColor.RED));
            return true;
        }

        int maxWithdraw = plugin.getConfig().getInt("blood.max-withdraw", 3);
        if (amount > maxWithdraw) {
            player.sendMessage(Component.text("Maximum withdraw is " + maxWithdraw + "!", NamedTextColor.RED));
            return true;
        }

        if (!plugin.getBloodManager().canWithdraw(player, amount)) {
            player.sendMessage(Component.text("You can't withdraw that much blood!", NamedTextColor.RED));
            player.sendMessage(Component.text("You can withdraw up to: " + plugin.getBloodManager().getMaxWithdraw(player), NamedTextColor.GRAY));
            return true;
        }

        // Remove blood and give item
        plugin.getBloodManager().removeBlood(player, amount);

        // Give blood bottle item
        player.getInventory().addItem(BloodBottleItem.create(amount));

        player.sendMessage(Component.text("Withdrew " + amount + " blood into a bottle!", NamedTextColor.GREEN));

        return true;
    }
}
