package com.bloodsmp.commands;

import com.bloodsmp.BloodSMP;
import com.bloodsmp.weapons.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class GiveBloodWeaponCommand implements CommandExecutor {

    private final BloodSMP plugin;

    public GiveBloodWeaponCommand(BloodSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bloodsmp.admin")) {
            sender.sendMessage(Component.text("No permission!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /givebloodweapon <player> <weapon>", NamedTextColor.RED));
            sender.sendMessage(Component.text("Weapons: blade, mace, axe, crossbow", NamedTextColor.GRAY));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return true;
        }

        String weaponName = args[1].toLowerCase();
        ItemStack weapon = null;

        switch (weaponName) {
            case "blade" -> weapon = new BloodBladeWeapon(plugin).createWeapon();
            case "mace" -> weapon = new BloodMaceWeapon(plugin).createWeapon();
            case "axe" -> weapon = new BloodAxeWeapon(plugin).createWeapon();
            case "crossbow" -> weapon = new BloodCrossbowWeapon(plugin).createWeapon();
            default -> {
                sender.sendMessage(Component.text("Invalid weapon! Options: blade, mace, axe, crossbow", NamedTextColor.RED));
                return true;
            }
        }

        target.getInventory().addItem(weapon);
        sender.sendMessage(Component.text("Gave " + target.getName() + " a Blood " + weaponName.substring(0, 1).toUpperCase() + weaponName.substring(1), NamedTextColor.GREEN));
        target.sendMessage(Component.text("You received a Blood weapon!", NamedTextColor.DARK_RED));

        return true;
    }
}
