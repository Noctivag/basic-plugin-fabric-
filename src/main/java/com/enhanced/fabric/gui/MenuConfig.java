package com.enhanced.fabric.gui;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration structure for GUI menus.
 * Similar to Deluxe Menus format.
 */
public class MenuConfig {
    public String name;
    public String title;
    public int size = 54; // Default 6 rows (54 slots)
    public String openCommand;
    public String permission;
    public boolean updateOnTick = false;
    public int updateInterval = 20; // ticks
    public List<MenuItem> items = new ArrayList<>();

    public static class MenuItem {
        public int slot;
        public String material = "STONE";
        public String displayName = "&fItem";
        public List<String> lore = new ArrayList<>();
        public int amount = 1;
        public boolean glowing = false;
        public int customModelData = 0;
        public List<MenuAction> leftClickActions = new ArrayList<>();
        public List<MenuAction> rightClickActions = new ArrayList<>();
        public List<MenuAction> middleClickActions = new ArrayList<>();
        public String viewPermission;
    }

    public static class MenuAction {
        public String type; // COMMAND, SERVER, CLOSE, OPEN_MENU, CONSOLE_COMMAND
        public String action;
        public String permission;
        public String denyMessage = "&cYou don't have permission to do this!";
    }
}
