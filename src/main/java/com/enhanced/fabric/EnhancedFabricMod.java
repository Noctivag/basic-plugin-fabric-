package com.enhanced.fabric;

import com.enhanced.fabric.chat.ChatManager;
import com.enhanced.fabric.commands.CommandRegistry;
import com.enhanced.fabric.config.ConfigManager;
import com.enhanced.fabric.database.DatabaseManager;
import com.enhanced.fabric.economy.EconomyManager;
import com.enhanced.fabric.events.PlayerEventHandler;
import com.enhanced.fabric.gui.MenuManager;
import com.enhanced.fabric.gui.MenuClickHandler;
import com.enhanced.fabric.teleport.TeleportManager;
import com.enhanced.fabric.util.PermissionUtil;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entry point for the Enhanced Fabric Plugin.
 * Initializes all features based on configuration.
 */
public class EnhancedFabricMod implements ModInitializer {
    public static final String MOD_ID = "enhancedfabric";
    public static final Logger LOGGER = LoggerFactory.getLogger("EnhancedFabric");

    private static EnhancedFabricMod instance;
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private TeleportManager teleportManager;
    private EconomyManager economyManager;
    private ChatManager chatManager;
    private MenuManager menuManager;

    @Override
    public void onInitialize() {
        instance = this;
        LOGGER.info("========================================");
        LOGGER.info("Enhanced Fabric Plugin - Initializing");
        LOGGER.info("========================================");

        // Load configuration first
        initializeConfig();

        // Initialize LuckPerms integration
        initializeLuckPerms();

        // Initialize database
        initializeDatabase();

        // Initialize feature managers
        initializeManagers();

        // Register event handlers
        registerEvents();

        // Register commands
        registerCommands();

        LOGGER.info("========================================");
        LOGGER.info("Enhanced Fabric Plugin - Initialized Successfully!");
        LOGGER.info("Loaded Features:");
        logEnabledFeatures();
        LOGGER.info("========================================");
    }

    private void initializeConfig() {
        LOGGER.info("Loading configuration...");
        configManager = new ConfigManager();
    }

    private void initializeLuckPerms() {
        if (configManager.getConfig().luckPerms.enabled) {
            LOGGER.info("Initializing LuckPerms integration...");
            PermissionUtil.initialize();
        }
    }

    private void initializeDatabase() {
        if (configManager.getConfig().database.enabled) {
            LOGGER.info("Initializing database...");
            databaseManager = new DatabaseManager(configManager.getConfig().database);
            databaseManager.initialize();
        }
    }

    private void initializeManagers() {
        // Teleport Manager
        if (configManager.getConfig().teleport.enabled) {
            LOGGER.info("Initializing Teleport Manager...");
            teleportManager = new TeleportManager(configManager, databaseManager);
        }

        // Economy Manager
        if (configManager.getConfig().economy.enabled) {
            LOGGER.info("Initializing Economy Manager...");
            economyManager = new EconomyManager(configManager, databaseManager);
        }

        // Chat Manager
        if (configManager.getConfig().chat.enabled) {
            LOGGER.info("Initializing Chat Manager...");
            chatManager = new ChatManager(configManager);
        }

        // GUI Menu Manager
        if (configManager.getConfig().guiMenu.enabled) {
            LOGGER.info("Initializing GUI Menu Manager...");
            menuManager = new MenuManager(this);
        }
    }

    private void registerEvents() {
        LOGGER.info("Registering event handlers...");

        if (configManager.getConfig().playerEvents.enabled) {
            PlayerEventHandler.register(this);
        }

        if (configManager.getConfig().guiMenu.enabled) {
            MenuClickHandler.register(this);
        }
    }

    private void registerCommands() {
        LOGGER.info("Registering commands...");
        CommandRegistry.registerAll(this);
    }

    private void logEnabledFeatures() {
        var config = configManager.getConfig();
        if (config.playerEvents.enabled) LOGGER.info("  - Player Events");
        if (config.teleport.enabled) LOGGER.info("  - Teleportation System");
        if (config.chat.enabled) LOGGER.info("  - Chat Management");
        if (config.economy.enabled) LOGGER.info("  - Economy System");
        if (config.moderation.enabled) LOGGER.info("  - Moderation Tools");
        if (config.playerInfo.enabled) LOGGER.info("  - Player Information");
        if (config.world.enabled) LOGGER.info("  - World Management");
        if (config.utility.enabled) LOGGER.info("  - Utility Commands");
        if (config.luckPerms.enabled) LOGGER.info("  - LuckPerms Integration");
        if (config.database.enabled) LOGGER.info("  - Database Persistence");
        if (config.guiMenu.enabled) LOGGER.info("  - GUI Menu System");
    }

    public void shutdown() {
        LOGGER.info("Shutting down Enhanced Fabric Plugin...");

        if (databaseManager != null) {
            databaseManager.close();
        }

        LOGGER.info("Enhanced Fabric Plugin shut down successfully");
    }

    // Getters
    public static EnhancedFabricMod getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public TeleportManager getTeleportManager() {
        return teleportManager;
    }

    public EconomyManager getEconomyManager() {
        return economyManager;
    }

    public ChatManager getChatManager() {
        return chatManager;
    }

    public MenuManager getMenuManager() {
        return menuManager;
    }
}
