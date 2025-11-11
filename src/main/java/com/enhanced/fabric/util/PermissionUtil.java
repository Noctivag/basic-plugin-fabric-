package com.enhanced.fabric.util;

import com.enhanced.fabric.EnhancedFabricMod;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.types.PrefixNode;
import net.luckperms.api.node.types.SuffixNode;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Utility class for LuckPerms integration.
 * Provides permission checking and group/prefix/suffix retrieval.
 */
public class PermissionUtil {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnhancedFabric");
    private static LuckPerms luckPerms = null;
    private static boolean luckPermsAvailable = false;

    /**
     * Initializes LuckPerms integration if available.
     */
    public static void initialize() {
        try {
            luckPerms = LuckPermsProvider.get();
            luckPermsAvailable = true;
            LOGGER.info("LuckPerms integration enabled successfully");
        } catch (IllegalStateException e) {
            luckPermsAvailable = false;
            LOGGER.warn("LuckPerms not found - permission checks will use Fabric's default system");
        }
    }

    /**
     * Checks if LuckPerms is available.
     */
    public static boolean isLuckPermsAvailable() {
        return luckPermsAvailable;
    }

    /**
     * Gets the LuckPerms instance.
     */
    public static LuckPerms getLuckPerms() {
        return luckPerms;
    }

    /**
     * Checks if a player has a specific permission.
     * Falls back to checking command permission level if LuckPerms is not available.
     *
     * @param player The player to check
     * @param permission The permission node to check
     * @return true if the player has the permission
     */
    public static boolean hasPermission(ServerPlayerEntity player, String permission) {
        if (!luckPermsAvailable) {
            // Fallback to Minecraft's permission level system
            return checkMinecraftPermission(player, permission);
        }

        try {
            User user = luckPerms.getUserManager().getUser(player.getUuid());
            if (user == null) {
                LOGGER.warn("Could not find LuckPerms user for {}", player.getName().getString());
                return checkMinecraftPermission(player, permission);
            }

            return user.getCachedData().getPermissionData().checkPermission(permission).asBoolean();
        } catch (Exception e) {
            LOGGER.error("Error checking permission {} for player {}", permission, player.getName().getString(), e);
            return checkMinecraftPermission(player, permission);
        }
    }

    /**
     * Fallback permission check using Minecraft's permission level system.
     */
    private static boolean checkMinecraftPermission(ServerPlayerEntity player, String permission) {
        // Map common permission nodes to permission levels
        if (permission.startsWith("enhancedfabric.admin")) {
            return player.hasPermissionLevel(4);
        } else if (permission.startsWith("enhancedfabric.mod")) {
            return player.hasPermissionLevel(3);
        } else if (permission.startsWith("enhancedfabric.vip")) {
            return player.hasPermissionLevel(2);
        } else {
            return player.hasPermissionLevel(0); // Default: everyone
        }
    }

    /**
     * Gets the player's primary group from LuckPerms.
     *
     * @param uuid The player's UUID
     * @return The primary group name, or "default" if not found
     */
    public static String getPrimaryGroup(UUID uuid) {
        if (!luckPermsAvailable) {
            return EnhancedFabricMod.getInstance()
                    .getConfigManager()
                    .getConfig()
                    .luckPerms
                    .defaultGroup;
        }

        try {
            User user = luckPerms.getUserManager().getUser(uuid);
            if (user == null) return "default";
            return user.getPrimaryGroup();
        } catch (Exception e) {
            LOGGER.error("Error getting primary group for UUID {}", uuid, e);
            return "default";
        }
    }

    /**
     * Gets the player's prefix from LuckPerms.
     *
     * @param uuid The player's UUID
     * @return The player's prefix, or empty string if not found
     */
    public static String getPrefix(UUID uuid) {
        if (!luckPermsAvailable) return "";

        try {
            User user = luckPerms.getUserManager().getUser(uuid);
            if (user == null) return "";

            return user.getNodes().stream()
                    .filter(node -> node instanceof PrefixNode)
                    .map(node -> ((PrefixNode) node).getMetaValue())
                    .findFirst()
                    .orElse("");
        } catch (Exception e) {
            LOGGER.error("Error getting prefix for UUID {}", uuid, e);
            return "";
        }
    }

    /**
     * Gets the player's suffix from LuckPerms.
     *
     * @param uuid The player's UUID
     * @return The player's suffix, or empty string if not found
     */
    public static String getSuffix(UUID uuid) {
        if (!luckPermsAvailable) return "";

        try {
            User user = luckPerms.getUserManager().getUser(uuid);
            if (user == null) return "";

            return user.getNodes().stream()
                    .filter(node -> node instanceof SuffixNode)
                    .map(node -> ((SuffixNode) node).getMetaValue())
                    .findFirst()
                    .orElse("");
        } catch (Exception e) {
            LOGGER.error("Error getting suffix for UUID {}", uuid, e);
            return "";
        }
    }

    /**
     * Gets a formatted display name for a player including prefix and suffix.
     *
     * @param player The player
     * @return Formatted display name
     */
    public static String getDisplayName(ServerPlayerEntity player) {
        if (!luckPermsAvailable) {
            return player.getName().getString();
        }

        String prefix = getPrefix(player.getUuid());
        String suffix = getSuffix(player.getUuid());
        String name = player.getName().getString();

        return (prefix.isEmpty() ? "" : prefix + " ") + name + (suffix.isEmpty() ? "" : " " + suffix);
    }
}
