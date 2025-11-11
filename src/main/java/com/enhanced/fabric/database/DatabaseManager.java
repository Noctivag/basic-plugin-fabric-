package com.enhanced.fabric.database;

import com.enhanced.fabric.config.ModConfig;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.sql.*;
import java.util.UUID;

/**
 * Manages database connections and operations for persistent data storage.
 */
public class DatabaseManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnhancedFabric");
    private final ModConfig.DatabaseConfig config;
    private Connection connection;
    private final String tablePrefix;

    public DatabaseManager(ModConfig.DatabaseConfig config) {
        this.config = config;
        this.tablePrefix = config.tablePrefix;
    }

    /**
     * Initializes the database connection and creates tables.
     */
    public void initialize() {
        try {
            connectDatabase();
            createTables();
            LOGGER.info("Database initialized successfully");
        } catch (SQLException e) {
            LOGGER.error("Failed to initialize database", e);
        }
    }

    /**
     * Establishes a database connection.
     */
    private void connectDatabase() throws SQLException {
        if (config.type.equalsIgnoreCase("sqlite")) {
            Path dataDir = FabricLoader.getInstance().getGameDir().resolve("config").resolve("enhanced-fabric");
            dataDir.toFile().mkdirs();
            String url = "jdbc:sqlite:" + dataDir.resolve("data.db").toString();
            connection = DriverManager.getConnection(url);
            LOGGER.info("Connected to SQLite database");
        } else if (config.type.equalsIgnoreCase("mysql")) {
            String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=UTC",
                    config.host, config.port, config.database);
            connection = DriverManager.getConnection(url, config.username, config.password);
            LOGGER.info("Connected to MySQL database");
        } else {
            throw new SQLException("Unsupported database type: " + config.type);
        }
    }

    /**
     * Creates necessary database tables.
     */
    private void createTables() throws SQLException {
        // Player data table
        executeUpdate(String.format(
                "CREATE TABLE IF NOT EXISTS %splayers (" +
                        "uuid VARCHAR(36) PRIMARY KEY, " +
                        "username VARCHAR(16) NOT NULL, " +
                        "first_join BIGINT NOT NULL, " +
                        "last_join BIGINT NOT NULL, " +
                        "last_quit BIGINT, " +
                        "playtime BIGINT DEFAULT 0, " +
                        "nickname VARCHAR(32)" +
                        ")", tablePrefix
        ));

        // Homes table
        executeUpdate(String.format(
                "CREATE TABLE IF NOT EXISTS %shomes (" +
                        "id INTEGER PRIMARY KEY %s, " +
                        "player_uuid VARCHAR(36) NOT NULL, " +
                        "name VARCHAR(32) NOT NULL, " +
                        "world VARCHAR(64) NOT NULL, " +
                        "x DOUBLE NOT NULL, " +
                        "y DOUBLE NOT NULL, " +
                        "z DOUBLE NOT NULL, " +
                        "yaw FLOAT NOT NULL, " +
                        "pitch FLOAT NOT NULL, " +
                        "UNIQUE(player_uuid, name)" +
                        ")", tablePrefix,
                config.type.equalsIgnoreCase("sqlite") ? "AUTOINCREMENT" : "AUTO_INCREMENT"
        ));

        // Warps table
        executeUpdate(String.format(
                "CREATE TABLE IF NOT EXISTS %swarps (" +
                        "id INTEGER PRIMARY KEY %s, " +
                        "name VARCHAR(32) UNIQUE NOT NULL, " +
                        "world VARCHAR(64) NOT NULL, " +
                        "x DOUBLE NOT NULL, " +
                        "y DOUBLE NOT NULL, " +
                        "z DOUBLE NOT NULL, " +
                        "yaw FLOAT NOT NULL, " +
                        "pitch FLOAT NOT NULL" +
                        ")", tablePrefix,
                config.type.equalsIgnoreCase("sqlite") ? "AUTOINCREMENT" : "AUTO_INCREMENT"
        ));

        // Economy table
        executeUpdate(String.format(
                "CREATE TABLE IF NOT EXISTS %seconomy (" +
                        "player_uuid VARCHAR(36) PRIMARY KEY, " +
                        "balance DOUBLE DEFAULT 0.0, " +
                        "last_daily BIGINT" +
                        ")", tablePrefix
        ));

        // Warnings table
        executeUpdate(String.format(
                "CREATE TABLE IF NOT EXISTS %swarnings (" +
                        "id INTEGER PRIMARY KEY %s, " +
                        "player_uuid VARCHAR(36) NOT NULL, " +
                        "moderator_uuid VARCHAR(36) NOT NULL, " +
                        "reason TEXT NOT NULL, " +
                        "timestamp BIGINT NOT NULL" +
                        ")", tablePrefix,
                config.type.equalsIgnoreCase("sqlite") ? "AUTOINCREMENT" : "AUTO_INCREMENT"
        ));

        // Mutes table
        executeUpdate(String.format(
                "CREATE TABLE IF NOT EXISTS %smutes (" +
                        "player_uuid VARCHAR(36) PRIMARY KEY, " +
                        "moderator_uuid VARCHAR(36) NOT NULL, " +
                        "reason TEXT NOT NULL, " +
                        "timestamp BIGINT NOT NULL, " +
                        "expires BIGINT" +
                        ")", tablePrefix
        ));

        LOGGER.info("Database tables created/verified");
    }

    /**
     * Executes an SQL update statement.
     */
    public void executeUpdate(String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            stmt.executeUpdate();
        }
    }

    /**
     * Executes an SQL query and returns the ResultSet.
     */
    public ResultSet executeQuery(String sql, Object... params) throws SQLException {
        PreparedStatement stmt = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            stmt.setObject(i + 1, params[i]);
        }
        return stmt.executeQuery();
    }

    /**
     * Creates or updates a player record.
     */
    public void upsertPlayer(UUID uuid, String username) {
        try {
            long now = System.currentTimeMillis();
            String sql;

            if (config.type.equalsIgnoreCase("sqlite")) {
                sql = String.format(
                        "INSERT INTO %splayers (uuid, username, first_join, last_join) " +
                                "VALUES (?, ?, ?, ?) " +
                                "ON CONFLICT(uuid) DO UPDATE SET username=?, last_join=?",
                        tablePrefix
                );
                executeUpdate(sql, uuid.toString(), username, now, now, username, now);
            } else {
                sql = String.format(
                        "INSERT INTO %splayers (uuid, username, first_join, last_join) " +
                                "VALUES (?, ?, ?, ?) " +
                                "ON DUPLICATE KEY UPDATE username=?, last_join=?",
                        tablePrefix
                );
                executeUpdate(sql, uuid.toString(), username, now, now, username, now);
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to upsert player data", e);
        }
    }

    /**
     * Updates player quit time and playtime.
     */
    public void updatePlayerQuit(UUID uuid, long playtimeIncrement) {
        try {
            String sql = String.format(
                    "UPDATE %splayers SET last_quit = ?, playtime = playtime + ? WHERE uuid = ?",
                    tablePrefix
            );
            executeUpdate(sql, System.currentTimeMillis(), playtimeIncrement, uuid.toString());
        } catch (SQLException e) {
            LOGGER.error("Failed to update player quit data", e);
        }
    }

    /**
     * Gets the database connection.
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * Gets the table prefix.
     */
    public String getTablePrefix() {
        return tablePrefix;
    }

    /**
     * Closes the database connection.
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                LOGGER.info("Database connection closed");
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to close database connection", e);
        }
    }
}
