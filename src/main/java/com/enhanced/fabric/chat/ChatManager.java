package com.enhanced.fabric.chat;

import com.enhanced.fabric.config.ConfigManager;
import com.enhanced.fabric.config.ModConfig;
import com.enhanced.fabric.util.PermissionUtil;
import com.enhanced.fabric.util.TextUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Manages chat features including formatting, anti-spam, and moderation.
 */
public class ChatManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnhancedFabric");
    private final ConfigManager configManager;
    private final Map<UUID, List<Long>> messageTimestamps = new HashMap<>();
    private final Map<UUID, Long> mutedPlayers = new HashMap<>();

    public ChatManager(ConfigManager configManager) {
        this.configManager = configManager;
    }

    /**
     * Processes a chat message through all filters and formatting.
     *
     * @return null if message should be blocked, formatted message otherwise
     */
    public Text processMessage(ServerPlayerEntity player, String message) {
        ModConfig.ChatConfig config = configManager.getConfig().chat;

        if (!config.enabled) {
            return Text.literal("<" + player.getName().getString() + "> " + message);
        }

        // Check if player is muted
        if (isMuted(player.getUuid())) {
            return null;
        }

        // Anti-spam check
        if (config.antiSpam && !checkSpam(player.getUuid())) {
            player.sendMessage(TextUtil.colorize("&cYou are sending messages too quickly!"), false);
            return null;
        }

        // Anti-caps check
        if (config.antiCaps && hasTooManyCaps(message)) {
            message = message.toLowerCase();
        }

        // Anti-swear check
        if (config.antiSwear && containsSwearWords(message, config.blacklistedWords)) {
            player.sendMessage(TextUtil.colorize("&cYour message contains inappropriate language!"), false);
            return null;
        }

        // Format the message
        if (config.chatFormatting) {
            return formatMessage(player, message);
        }

        return Text.literal("<" + player.getName().getString() + "> " + message);
    }

    /**
     * Formats a chat message with player prefix/suffix and colors.
     */
    private Text formatMessage(ServerPlayerEntity player, String message) {
        ModConfig.ChatConfig config = configManager.getConfig().chat;
        String format = config.chatFormat;

        // Get player display name with prefix/suffix if LuckPerms is available
        String displayName = PermissionUtil.isLuckPermsAvailable() ?
                PermissionUtil.getDisplayName(player) :
                player.getName().getString();

        // Replace placeholders
        String formatted = format
                .replace("%player%", displayName)
                .replace("%message%", message);

        return TextUtil.colorize(formatted);
    }

    /**
     * Checks if a player is sending messages too quickly.
     */
    private boolean checkSpam(UUID uuid) {
        ModConfig.ChatConfig config = configManager.getConfig().chat;
        long now = System.currentTimeMillis();
        long windowMs = config.spamTimeWindow * 1000L;

        List<Long> timestamps = messageTimestamps.computeIfAbsent(uuid, k -> new ArrayList<>());

        // Remove old timestamps
        timestamps.removeIf(timestamp -> now - timestamp > windowMs);

        // Check if too many messages in window
        if (timestamps.size() >= config.spamMessageThreshold) {
            return false;
        }

        timestamps.add(now);
        return true;
    }

    /**
     * Checks if a message has too many capital letters.
     */
    private boolean hasTooManyCaps(String message) {
        ModConfig.ChatConfig config = configManager.getConfig().chat;

        if (message.length() < 5) return false; // Don't check short messages

        int capsCount = 0;
        for (char c : message.toCharArray()) {
            if (Character.isUpperCase(c)) {
                capsCount++;
            }
        }

        double capsPercentage = (capsCount / (double) message.length()) * 100;
        return capsPercentage > config.capsPercentageThreshold;
    }

    /**
     * Checks if a message contains blacklisted words.
     */
    private boolean containsSwearWords(String message, String[] blacklist) {
        String lowerMessage = message.toLowerCase();

        for (String word : blacklist) {
            if (lowerMessage.contains(word.toLowerCase())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Mutes a player.
     */
    public void mutePlayer(UUID uuid, long durationMs) {
        if (durationMs > 0) {
            mutedPlayers.put(uuid, System.currentTimeMillis() + durationMs);
        } else {
            mutedPlayers.put(uuid, Long.MAX_VALUE); // Permanent mute
        }
    }

    /**
     * Unmutes a player.
     */
    public void unmutePlayer(UUID uuid) {
        mutedPlayers.remove(uuid);
    }

    /**
     * Checks if a player is muted.
     */
    public boolean isMuted(UUID uuid) {
        Long muteExpiry = mutedPlayers.get(uuid);

        if (muteExpiry == null) {
            return false;
        }

        if (muteExpiry == Long.MAX_VALUE) {
            return true; // Permanent mute
        }

        if (System.currentTimeMillis() >= muteExpiry) {
            mutedPlayers.remove(uuid); // Mute expired
            return false;
        }

        return true;
    }

    /**
     * Gets the remaining mute time in seconds.
     */
    public long getMuteRemaining(UUID uuid) {
        Long muteExpiry = mutedPlayers.get(uuid);

        if (muteExpiry == null) {
            return 0;
        }

        if (muteExpiry == Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }

        long remaining = (muteExpiry - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }

    /**
     * Clears all chat messages from the server.
     */
    public void clearChat() {
        // Would need to be implemented with message interception
        // This is a placeholder
        LOGGER.info("Chat cleared");
    }
}
