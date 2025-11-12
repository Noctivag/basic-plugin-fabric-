package com.enhanced.fabric.gui;

import com.enhanced.fabric.EnhancedFabricMod;
import com.enhanced.fabric.util.PermissionUtil;
import com.enhanced.fabric.util.TextUtil;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages all GUI menus and their configurations.
 */
public class MenuManager {
    private final EnhancedFabricMod mod;
    private final Gson gson;
    private final Map<String, MenuConfig> menus;
    private final Map<String, MenuInventory> activeMenus;

    public MenuManager(EnhancedFabricMod mod) {
        this.mod = mod;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.menus = new HashMap<>();
        this.activeMenus = new HashMap<>();
        loadMenus();
    }

    private void loadMenus() {
        String menusDir = mod.getConfigManager().getConfig().guiMenu.menusDirectory;
        Path menusPath = Paths.get(menusDir);

        try {
            // Create menus directory if it doesn't exist
            if (!Files.exists(menusPath)) {
                Files.createDirectories(menusPath);
                EnhancedFabricMod.LOGGER.info("Created menus directory: " + menusDir);
                createDefaultMenus();
            }

            // Load all menu files
            Map<String, String> menuFiles = mod.getConfigManager().getConfig().guiMenu.menuFiles;
            for (Map.Entry<String, String> entry : menuFiles.entrySet()) {
                String menuId = entry.getKey();
                String fileName = entry.getValue();
                loadMenu(menuId, menusDir + "/" + fileName);
            }

            EnhancedFabricMod.LOGGER.info("Loaded " + menus.size() + " GUI menus");
        } catch (IOException e) {
            EnhancedFabricMod.LOGGER.error("Failed to create menus directory", e);
        }
    }

    private void loadMenu(String menuId, String filePath) {
        File menuFile = new File(filePath);

        if (!menuFile.exists()) {
            EnhancedFabricMod.LOGGER.warn("Menu file not found: " + filePath);
            return;
        }

        try (FileReader reader = new FileReader(menuFile)) {
            MenuConfig config = gson.fromJson(reader, MenuConfig.class);
            menus.put(menuId, config);
            EnhancedFabricMod.LOGGER.info("Loaded menu: " + menuId + " (" + config.name + ")");
        } catch (IOException e) {
            EnhancedFabricMod.LOGGER.error("Failed to load menu: " + filePath, e);
        }
    }

    private void createDefaultMenus() {
        createMainMenu();
        createServerSelectorMenu();
    }

    private void createMainMenu() {
        MenuConfig menu = new MenuConfig();
        menu.name = "main";
        menu.title = "&6&lMain Menu";
        menu.size = 27; // 3 rows
        menu.openCommand = "menu";
        menu.permission = "";

        // Server selector item
        MenuConfig.MenuItem serverItem = new MenuConfig.MenuItem();
        serverItem.slot = 11;
        serverItem.material = "COMPASS";
        serverItem.displayName = "&b&lServer Selector";
        serverItem.lore.add("&7Click to view available servers");
        serverItem.lore.add("");
        serverItem.lore.add("&eClick to open!");
        serverItem.glowing = true;

        MenuConfig.MenuAction openServerMenu = new MenuConfig.MenuAction();
        openServerMenu.type = "OPEN_MENU";
        openServerMenu.action = "servers";
        serverItem.leftClickActions.add(openServerMenu);

        menu.items.add(serverItem);

        // Teleport hub item
        MenuConfig.MenuItem hubItem = new MenuConfig.MenuItem();
        hubItem.slot = 13;
        hubItem.material = "ENDER_PEARL";
        hubItem.displayName = "&d&lTeleport Hub";
        hubItem.lore.add("&7Quick teleport commands");
        hubItem.lore.add("");
        hubItem.lore.add("&eLeft Click: &fTeleport to spawn");
        hubItem.lore.add("&eRight Click: &fGo back");

        MenuConfig.MenuAction spawnAction = new MenuConfig.MenuAction();
        spawnAction.type = "COMMAND";
        spawnAction.action = "spawn";
        spawnAction.permission = "enhancedfabric.spawn";
        hubItem.leftClickActions.add(spawnAction);

        MenuConfig.MenuAction backAction = new MenuConfig.MenuAction();
        backAction.type = "COMMAND";
        backAction.action = "back";
        backAction.permission = "enhancedfabric.back";
        hubItem.rightClickActions.add(backAction);

        menu.items.add(hubItem);

        // Close button
        MenuConfig.MenuItem closeItem = new MenuConfig.MenuItem();
        closeItem.slot = 15;
        closeItem.material = "BARRIER";
        closeItem.displayName = "&c&lClose Menu";
        closeItem.lore.add("&7Click to close this menu");

        MenuConfig.MenuAction closeAction = new MenuConfig.MenuAction();
        closeAction.type = "CLOSE";
        closeItem.leftClickActions.add(closeAction);

        menu.items.add(closeItem);

        saveMenu(menu, "main_menu.json");
    }

    private void createServerSelectorMenu() {
        MenuConfig menu = new MenuConfig();
        menu.name = "servers";
        menu.title = "&b&lServer Selector";
        menu.size = 27; // 3 rows
        menu.permission = "";

        // Survival server
        MenuConfig.MenuItem survivalItem = new MenuConfig.MenuItem();
        survivalItem.slot = 10;
        survivalItem.material = "GRASS_BLOCK";
        survivalItem.displayName = "&a&lSurvival Server";
        survivalItem.lore.add("&7Join the survival server");
        survivalItem.lore.add("");
        survivalItem.lore.add("&eClick to connect!");

        MenuConfig.MenuAction survivalAction = new MenuConfig.MenuAction();
        survivalAction.type = "SERVER";
        survivalAction.action = "survival";
        survivalAction.permission = "";
        survivalItem.leftClickActions.add(survivalAction);

        menu.items.add(survivalItem);

        // Creative server
        MenuConfig.MenuItem creativeItem = new MenuConfig.MenuItem();
        creativeItem.slot = 12;
        creativeItem.material = "COMMAND_BLOCK";
        creativeItem.displayName = "&e&lCreative Server";
        creativeItem.lore.add("&7Join the creative server");
        creativeItem.lore.add("");
        creativeItem.lore.add("&eClick to connect!");

        MenuConfig.MenuAction creativeAction = new MenuConfig.MenuAction();
        creativeAction.type = "SERVER";
        creativeAction.action = "creative";
        creativeAction.permission = "";
        creativeItem.leftClickActions.add(creativeAction);

        menu.items.add(creativeItem);

        // Minigames server
        MenuConfig.MenuItem minigamesItem = new MenuConfig.MenuItem();
        minigamesItem.slot = 14;
        minigamesItem.material = "DIAMOND_SWORD";
        minigamesItem.displayName = "&c&lMinigames Server";
        minigamesItem.lore.add("&7Join the minigames server");
        minigamesItem.lore.add("");
        minigamesItem.lore.add("&eClick to connect!");

        MenuConfig.MenuAction minigamesAction = new MenuConfig.MenuAction();
        minigamesAction.type = "SERVER";
        minigamesAction.action = "minigames";
        minigamesAction.permission = "";
        minigamesItem.leftClickActions.add(minigamesAction);

        menu.items.add(minigamesItem);

        // Back button
        MenuConfig.MenuItem backItem = new MenuConfig.MenuItem();
        backItem.slot = 16;
        backItem.material = "ARROW";
        backItem.displayName = "&e&lBack";
        backItem.lore.add("&7Return to main menu");

        MenuConfig.MenuAction backAction = new MenuConfig.MenuAction();
        backAction.type = "OPEN_MENU";
        backAction.action = "main";
        backItem.leftClickActions.add(backAction);

        menu.items.add(backItem);

        saveMenu(menu, "server_selector.json");
    }

    private void saveMenu(MenuConfig menu, String fileName) {
        String menusDir = mod.getConfigManager().getConfig().guiMenu.menusDirectory;
        String filePath = menusDir + "/" + fileName;

        try {
            Path path = Paths.get(filePath);
            Files.createDirectories(path.getParent());

            try (var writer = Files.newBufferedWriter(path)) {
                gson.toJson(menu, writer);
                EnhancedFabricMod.LOGGER.info("Created default menu: " + fileName);
            }
        } catch (IOException e) {
            EnhancedFabricMod.LOGGER.error("Failed to save menu: " + fileName, e);
        }
    }

    public void openMenu(ServerPlayerEntity player, String menuId) {
        MenuConfig config = menus.get(menuId);
        if (config == null) {
            player.sendMessage(TextUtil.colorize("&cMenu not found: " + menuId), false);
            return;
        }

        // Check permission
        if (config.permission != null && !config.permission.isEmpty()) {
            if (!PermissionUtil.hasPermission(player, config.permission)) {
                player.sendMessage(TextUtil.colorize("&cYou don't have permission to open this menu!"), false);
                return;
            }
        }

        // Create and open the menu inventory
        MenuInventory menuInventory = new MenuInventory(player, config, this);
        activeMenus.put(player.getUuidAsString(), menuInventory);
        menuInventory.open();
    }

    public MenuInventory getActiveMenu(ServerPlayerEntity player) {
        return activeMenus.get(player.getUuidAsString());
    }

    public void closeMenu(ServerPlayerEntity player) {
        activeMenus.remove(player.getUuidAsString());
    }

    public void reloadMenus() {
        menus.clear();
        activeMenus.clear();
        loadMenus();
    }

    public Map<String, MenuConfig> getMenus() {
        return menus;
    }

    public EnhancedFabricMod getMod() {
        return mod;
    }
}
