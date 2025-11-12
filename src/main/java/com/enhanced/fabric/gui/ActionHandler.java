package com.enhanced.fabric.gui;

import com.enhanced.fabric.EnhancedFabricMod;
import com.enhanced.fabric.util.PermissionUtil;
import com.enhanced.fabric.util.TextUtil;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Handles execution of menu actions.
 */
public class ActionHandler {

    public static void executeAction(ServerPlayerEntity player, MenuConfig.MenuAction action, MenuManager manager) {
        // Check permission
        if (action.permission != null && !action.permission.isEmpty()) {
            if (!PermissionUtil.hasPermission(player, action.permission)) {
                player.sendMessage(TextUtil.colorize(action.denyMessage), false);
                return;
            }
        }

        String actionType = action.type != null ? action.type.toUpperCase() : "";

        switch (actionType) {
            case "COMMAND":
                executePlayerCommand(player, action.action);
                break;

            case "CONSOLE_COMMAND":
                executeConsoleCommand(player, action.action);
                break;

            case "SERVER":
                switchServer(player, action.action);
                break;

            case "CLOSE":
                player.closeHandledScreen();
                manager.closeMenu(player);
                break;

            case "OPEN_MENU":
                player.closeHandledScreen();
                manager.closeMenu(player);
                manager.openMenu(player, action.action);
                break;

            default:
                EnhancedFabricMod.LOGGER.warn("Unknown action type: " + actionType);
                break;
        }
    }

    private static void executePlayerCommand(ServerPlayerEntity player, String command) {
        // Replace placeholders
        command = replacePlaceholders(player, command);

        // Remove leading slash if present
        if (command.startsWith("/")) {
            command = command.substring(1);
        }

        // Execute command as player
        player.getServer().getCommandManager().executeWithPrefix(
                player.getCommandSource(),
                command
        );
    }

    private static void executeConsoleCommand(ServerPlayerEntity player, String command) {
        // Replace placeholders
        command = replacePlaceholders(player, command);

        // Remove leading slash if present
        if (command.startsWith("/")) {
            command = command.substring(1);
        }

        // Execute command as console
        player.getServer().getCommandManager().executeWithPrefix(
                player.getServer().getCommandSource(),
                command
        );
    }

    private static void switchServer(ServerPlayerEntity player, String serverName) {
        // For Velocity proxy, we use the /server command
        // This command is intercepted by the proxy
        EnhancedFabricMod.LOGGER.info("Player " + player.getName().getString() + " switching to server: " + serverName);

        // Send player a message
        player.sendMessage(TextUtil.colorize("&aConnecting to &e" + serverName + "&a..."), false);

        // Close the menu
        player.closeHandledScreen();

        // Execute the server switch command
        // This assumes Velocity is configured to handle /server commands
        player.getServer().getCommandManager().executeWithPrefix(
                player.getCommandSource(),
                "server " + serverName
        );
    }

    private static String replacePlaceholders(ServerPlayerEntity player, String text) {
        return text
                .replace("{player}", player.getName().getString())
                .replace("{uuid}", player.getUuidAsString())
                .replace("{world}", player.getWorld().getRegistryKey().getValue().toString())
                .replace("{x}", String.valueOf(player.getBlockX()))
                .replace("{y}", String.valueOf(player.getBlockY()))
                .replace("{z}", String.valueOf(player.getBlockZ()));
    }
}
