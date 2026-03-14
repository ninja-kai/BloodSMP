package com.bloodsmp;

import com.bloodsmp.blood.BloodManager;
import com.bloodsmp.blood.types.*;
import com.bloodsmp.commands.*;
import com.bloodsmp.items.*;
import com.bloodsmp.listeners.*;
import com.bloodsmp.managers.*;
import com.bloodsmp.weapons.*;
import org.bukkit.plugin.java.JavaPlugin;

public class BloodSMP extends JavaPlugin {

    private static BloodSMP instance;

    private BloodManager bloodManager;
    private CooldownManager cooldownManager;
    private TrustManager trustManager;
    private PlayerDataManager playerDataManager;
    private ConfigManager configManager;
    private AbilityTrigger abilityTrigger;
    private LastImmortalManager lastImmortalManager;
    private StunManager stunManager;
    private com.bloodsmp.managers.BloodLevelBarManager bloodLevelBarManager;

    @Override
    public void onEnable() {
        instance = this;

        // Save default config
        saveDefaultConfig();

        // Initialize managers
        playerDataManager = new PlayerDataManager(this);
        cooldownManager = new CooldownManager();
        trustManager = new TrustManager(this);
        configManager = new ConfigManager(this);
        bloodManager = new BloodManager(this);
        abilityTrigger = new AbilityTrigger(this);
        lastImmortalManager = new LastImmortalManager(this);
        stunManager = new StunManager(this);
        bloodLevelBarManager = new com.bloodsmp.managers.BloodLevelBarManager(this);

        // Register blood types
        registerBloodTypes();

        // Register weapons
        registerWeapons();

        // Register listeners
        registerListeners();

        // Register items
        registerItems();

        // Register cooldown display
        new com.bloodsmp.listeners.CooldownDisplayListener(this);

        // Register commands
        registerCommands();

        getLogger().info("BloodSMP has been enabled!");
    }

    @Override
    public void onDisable() {
        // Save all player data
        if (playerDataManager != null) {
            playerDataManager.saveAllData();
        }
        if (trustManager != null) {
            trustManager.saveAllData();
        }

        getLogger().info("BloodSMP has been disabled!");
    }

    private void registerBloodTypes() {
        getServer().getPluginManager().registerEvents(new BlackBlood(this), this);
        getServer().getPluginManager().registerEvents(new WhiteBlood(this), this);
        getServer().getPluginManager().registerEvents(new RedBlood(this), this);
        getServer().getPluginManager().registerEvents(new BlueBlood(this), this);
        getServer().getPluginManager().registerEvents(new GreenBlood(this), this);
        getServer().getPluginManager().registerEvents(new PurpleBlood(this), this);
        getServer().getPluginManager().registerEvents(new SpectralBlood(this), this);
    }

    private void registerWeapons() {
        getServer().getPluginManager().registerEvents(new BloodBladeWeapon(this), this);
        getServer().getPluginManager().registerEvents(new BloodMaceWeapon(this), this);
        getServer().getPluginManager().registerEvents(new BloodAxeWeapon(this), this);
        getServer().getPluginManager().registerEvents(new BloodCrossbowWeapon(this), this);
    }

    private void registerListeners() {
        getServer()
            .getPluginManager()
            .registerEvents(new PlayerJoinListener(this), this);
        getServer()
            .getPluginManager()
            .registerEvents(new CombatListener(this), this);
        getServer().getPluginManager().registerEvents(stunManager, this);
        getServer().getPluginManager().registerEvents(bloodLevelBarManager, this);
    }

    private void registerItems() {
        new BloodBottleItem(this);
        new RerollItem(this);
    }

    private void registerCommands() {
        getCommand("blood").setExecutor(new BloodCommand(this));
        getCommand("withdraw").setExecutor(new WithdrawCommand(this));
        getCommand("setblood").setExecutor(new SetBloodCommand(this));
        getCommand("setbloodtype").setExecutor(new SetBloodTypeCommand(this));
        getCommand("givebloodweapon").setExecutor(
            new GiveBloodWeaponCommand(this)
        );
        getCommand("trust").setExecutor(new TrustCommand(this));
        getCommand("untrust").setExecutor(new UntrustCommand(this));
        getCommand("trustlist").setExecutor(new TrustListCommand(this));
        getCommand("givereroll").setExecutor(new GiveRerollCommand(this));
        getCommand("givebloodbottle").setExecutor(new GiveBloodBottleCommand(this));
        getCommand("bloodsmp").setExecutor(new ConfigCommand(this));
        getCommand("ability1").setExecutor(new Ability1Command(this));
        getCommand("ability2").setExecutor(new Ability2Command(this));
        getCommand("immortal").setExecutor(new ImmortalCommand(this));
    }

    public static BloodSMP getInstance() {
        return instance;
    }

    public BloodManager getBloodManager() {
        return bloodManager;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public TrustManager getTrustManager() {
        return trustManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public AbilityTrigger getAbilityTrigger() {
        return abilityTrigger;
    }

    public LastImmortalManager getLastImmortalManager() {
        return lastImmortalManager;
    }

    public StunManager getStunManager() {
        return stunManager;
    }

    public com.bloodsmp.managers.BloodLevelBarManager getBloodLevelBarManager() {
        return bloodLevelBarManager;
    }
}
