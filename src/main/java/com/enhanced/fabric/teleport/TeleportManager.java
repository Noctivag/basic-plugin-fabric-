package com.enhanced.fabric.teleport;

import com.enhanced.fabric.config.ConfigManager;
import com.enhanced.fabric.config.ModConfig;
import com.enhanced.fabric.database.DatabaseManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

/**
 * Manages teleportation features including homes, warps, and TPA requests.
 */
public class TeleportManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnhancedFabric");
    private final ConfigManager configManager;
    private final DatabaseManager databaseManager;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, TpaRequest> tpaRequests = new HashMap<>();
    private final Map<UUID, Location> backLocations = new HashMap<>();

    public TeleportManager(ConfigManager configManager, DatabaseManager databaseManager) {
        this.configManager = configManager;
        this.databaseManager = databaseManager;
    }

    /**
     * Sets a player's home location.
     */
    public boolean setHome(ServerPlayerEntity player, String name) {
        if (!configManager.getConfig().teleport.setHomeCommand) {
            return false;
        }

        try {
            int homeCount = getHomeCount(player.getUuid());
            if (homeCount >= configManager.getConfig().teleport.maxHomes) {
                return false; // Max homes reached
            }

            Location loc = new Location(player);
            String sql = String.format(
                    "INSERT INTO %shomes (player_uuid, name, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                            "ON CONFLICT(player_uuid, name) DO UPDATE SET world=?, x=?, y=?, z=?, yaw=?, pitch=?",
                    databaseManager.getTablePrefix()
            );

            databaseManager.executeUpdate(sql,
                    player.getUuid().toString(), name, loc.world, loc.x, loc.y, loc.z, loc.yaw, loc.pitch,
                    loc.world, loc.x, loc.y, loc.z, loc.yaw, loc.pitch
            );

            return true;
        } catch (SQLException e) {
            LOGGER.error("Failed to set home", e);
            return false;
        }
    }

    /**
     * Teleports a player to their home.
     */
    public boolean teleportHome(ServerPlayerEntity player, String name, MinecraftServer server) {
        if (!configManager.getConfig().teleport.homeCommand) {
            return false;
        }

        if (!checkCooldown(player)) {
            return false; // On cooldown
        }

        try {
            String sql = String.format(
                    "SELECT * FROM %shomes WHERE player_uuid = ? AND name = ?",
                    databaseManager.getTablePrefix()
            );

            ResultSet rs = databaseManager.executeQuery(sql, player.getUuid().toString(), name);

            if (rs.next()) {
                Location loc = new Location(
                        rs.getString("world"),
                        rs.getDouble("x"),
                        rs.getDouble("y"),
                        rs.getDouble("z"),
                        rs.getFloat("yaw"),
                        rs.getFloat("pitch")
                );

                saveBackLocation(player);
                teleport(player, loc, server);
                setCooldown(player);
                rs.close();
                return true;
            }

            rs.close();
            return false; // Home not found
        } catch (SQLException e) {
            LOGGER.error("Failed to teleport to home", e);
            return false;
        }
    }

    /**
     * Deletes a player's home.
     */
    public boolean deleteHome(ServerPlayerEntity player, String name) {
        try {
            String sql = String.format(
                    "DELETE FROM %shomes WHERE player_uuid = ? AND name = ?",
                    databaseManager.getTablePrefix()
            );

            databaseManager.executeUpdate(sql, player.getUuid().toString(), name);
            return true;
        } catch (SQLException e) {
            LOGGER.error("Failed to delete home", e);
            return false;
        }
    }

    /**
     * Gets the list of a player's homes.
     */
    public List<String> getHomes(UUID uuid) {
        List<String> homes = new ArrayList<>();

        try {
            String sql = String.format(
                    "SELECT name FROM %shomes WHERE player_uuid = ?",
                    databaseManager.getTablePrefix()
            );

            ResultSet rs = databaseManager.executeQuery(sql, uuid.toString());

            while (rs.next()) {
                homes.add(rs.getString("name"));
            }

            rs.close();
        } catch (SQLException e) {
            LOGGER.error("Failed to get homes", e);
        }

        return homes;
    }

    /**
     * Gets the number of homes a player has.
     */
    private int getHomeCount(UUID uuid) throws SQLException {
        String sql = String.format(
                "SELECT COUNT(*) as count FROM %shomes WHERE player_uuid = ?",
                databaseManager.getTablePrefix()
        );

        ResultSet rs = databaseManager.executeQuery(sql, uuid.toString());
        int count = rs.next() ? rs.getInt("count") : 0;
        rs.close();
        return count;
    }

    /**
     * Teleports a player to the spawn location.
     */
    public void teleportSpawn(ServerPlayerEntity player, MinecraftServer server) {
        if (!configManager.getConfig().teleport.spawnCommand) {
            return;
        }

        saveBackLocation(player);
        ServerWorld overworld = server.getOverworld();
        player.teleport(overworld,
                overworld.getSpawnPos().getX() + 0.5,
                overworld.getSpawnPos().getY(),
                overworld.getSpawnPos().getZ() + 0.5,
                0, 0);
        setCooldown(player);
    }

    /**
     * Creates a TPA request.
     */
    public void createTpaRequest(ServerPlayerEntity requester, ServerPlayerEntity target) {
        tpaRequests.put(target.getUuid(), new TpaRequest(requester.getUuid(), System.currentTimeMillis()));
    }

    /**
     * Accepts a TPA request.
     */
    public boolean acceptTpaRequest(ServerPlayerEntity accepter, MinecraftServer server) {
        TpaRequest request = tpaRequests.remove(accepter.getUuid());

        if (request == null) {
            return false; // No pending request
        }

        long timeout = configManager.getConfig().teleport.tpaTimeout * 1000L;
        if (System.currentTimeMillis() - request.timestamp > timeout) {
            return false; // Request expired
        }

        ServerPlayerEntity requester = server.getPlayerManager().getPlayer(request.requesterUuid);
        if (requester == null) {
            return false; // Requester offline
        }

        saveBackLocation(requester);
        requester.teleport(accepter.getServerWorld(),
                accepter.getX(), accepter.getY(), accepter.getZ(),
                accepter.getYaw(), accepter.getPitch());
        setCooldown(requester);

        return true;
    }

    /**
     * Teleports a player back to their previous location.
     */
    public boolean teleportBack(ServerPlayerEntity player, MinecraftServer server) {
        if (!configManager.getConfig().teleport.backCommand) {
            return false;
        }

        Location loc = backLocations.get(player.getUuid());
        if (loc == null) {
            return false; // No back location
        }

        teleport(player, loc, server);
        return true;
    }

    /**
     * Saves a player's current location for /back command.
     */
    private void saveBackLocation(ServerPlayerEntity player) {
        backLocations.put(player.getUuid(), new Location(player));
    }

    /**
     * Performs the actual teleportation.
     */
    private void teleport(ServerPlayerEntity player, Location loc, MinecraftServer server) {
        RegistryKey<net.minecraft.world.World> worldKey = RegistryKey.of(
                RegistryKeys.WORLD,
                new Identifier(loc.world)
        );

        ServerWorld world = server.getWorld(worldKey);
        if (world == null) {
            world = server.getOverworld();
        }

        player.teleport(world, loc.x, loc.y, loc.z, loc.yaw, loc.pitch);
    }

    /**
     * Checks if a player is on cooldown.
     */
    private boolean checkCooldown(ServerPlayerEntity player) {
        ModConfig.TeleportConfig config = configManager.getConfig().teleport;

        if (config.teleportCooldownBypass) {
            // Check permission for cooldown bypass
            // Simplified - would use PermissionUtil in full implementation
        }

        Long lastTeleport = cooldowns.get(player.getUuid());
        if (lastTeleport == null) {
            return true;
        }

        long cooldownMs = config.teleportCooldown * 1000L;
        return System.currentTimeMillis() - lastTeleport >= cooldownMs;
    }

    /**
     * Sets a cooldown for a player.
     */
    private void setCooldown(ServerPlayerEntity player) {
        cooldowns.put(player.getUuid(), System.currentTimeMillis());
    }

    /**
     * Gets the remaining cooldown time in seconds.
     */
    public int getCooldownRemaining(UUID uuid) {
        Long lastTeleport = cooldowns.get(uuid);
        if (lastTeleport == null) {
            return 0;
        }

        int cooldownSeconds = configManager.getConfig().teleport.teleportCooldown;
        long elapsed = (System.currentTimeMillis() - lastTeleport) / 1000;
        int remaining = (int) (cooldownSeconds - elapsed);

        return Math.max(0, remaining);
    }

    /**
     * Represents a location in the world.
     */
    public static class Location {
        public final String world;
        public final double x, y, z;
        public final float yaw, pitch;

        public Location(ServerPlayerEntity player) {
            this.world = player.getServerWorld().getRegistryKey().getValue().toString();
            this.x = player.getX();
            this.y = player.getY();
            this.z = player.getZ();
            this.yaw = player.getYaw();
            this.pitch = player.getPitch();
        }

        public Location(String world, double x, double y, double z, float yaw, float pitch) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    /**
     * Represents a TPA request.
     */
    private static class TpaRequest {
        public final UUID requesterUuid;
        public final long timestamp;

        public TpaRequest(UUID requesterUuid, long timestamp) {
            this.requesterUuid = requesterUuid;
            this.timestamp = timestamp;
        }
    }
}
