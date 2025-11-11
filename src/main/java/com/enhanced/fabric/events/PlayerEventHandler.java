package com.enhanced.fabric.events;

import com.enhanced.fabric.EnhancedFabricMod;
import com.enhanced.fabric.config.ModConfig;
import com.enhanced.fabric.util.TextUtil;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Handles player join and leave events with configurable messages and features.
 */
public class PlayerEventHandler {
    private static final Map<UUID, Long> joinTimes = new HashMap<>();

    /**
     * Registers all player event handlers.
     */
    public static void register(EnhancedFabricMod mod) {
        ModConfig config = mod.getConfigManager().getConfig();

        if (!config.playerEvents.enabled) {
            return;
        }

        // Player join event
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            UUID uuid = player.getUuid();
            String username = player.getName().getString();

            // Track join time for playtime calculation
            joinTimes.put(uuid, System.currentTimeMillis());

            // Update database
            if (mod.getDatabaseManager() != null) {
                mod.getDatabaseManager().upsertPlayer(uuid, username);
            }

            // Initialize economy balance if enabled
            if (config.economy.enabled && config.economy.economyOnJoin && mod.getEconomyManager() != null) {
                mod.getEconomyManager().ensureAccount(uuid);
            }

            // Send welcome message
            if (config.playerEvents.welcomeMessage) {
                String message = TextUtil.replacePlaceholders(
                        config.playerEvents.welcomeMessageFormat,
                        "%player%", username
                );

                if (config.playerEvents.broadcastJoinLeave) {
                    server.getPlayerManager().broadcast(TextUtil.colorize(message), false);
                } else {
                    player.sendMessage(TextUtil.colorize(message), false);
                }
            }

            // Check if first join
            if (config.playerEvents.firstJoinReward) {
                // This would need database check - simplified for now
                if (mod.getDatabaseManager() != null) {
                    // Could check if this is genuinely first join and give rewards
                }
            }
        });

        // Player leave event
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            UUID uuid = player.getUuid();
            String username = player.getName().getString();

            // Calculate playtime
            Long joinTime = joinTimes.remove(uuid);
            if (joinTime != null && mod.getDatabaseManager() != null) {
                long playtime = System.currentTimeMillis() - joinTime;
                mod.getDatabaseManager().updatePlayerQuit(uuid, playtime);
            }

            // Send farewell message
            if (config.playerEvents.farewellMessage) {
                String message = TextUtil.replacePlaceholders(
                        config.playerEvents.farewellMessageFormat,
                        "%player%", username
                );

                if (config.playerEvents.broadcastJoinLeave) {
                    server.getPlayerManager().broadcast(TextUtil.colorize(message), false);
                }
            }
        });
    }
}
