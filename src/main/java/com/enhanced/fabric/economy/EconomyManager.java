package com.enhanced.fabric.economy;

import com.enhanced.fabric.config.ConfigManager;
import com.enhanced.fabric.config.ModConfig;
import com.enhanced.fabric.database.DatabaseManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

/**
 * Manages the plugin's economy system including balances, transactions, and rewards.
 */
public class EconomyManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnhancedFabric");
    private final ConfigManager configManager;
    private final DatabaseManager databaseManager;
    private final Map<UUID, Double> balanceCache = new HashMap<>();

    public EconomyManager(ConfigManager configManager, DatabaseManager databaseManager) {
        this.configManager = configManager;
        this.databaseManager = databaseManager;
    }

    /**
     * Ensures a player has an economy account.
     */
    public void ensureAccount(UUID uuid) {
        if (databaseManager == null) return;

        try {
            String checkSql = String.format(
                    "SELECT balance FROM %seconomy WHERE player_uuid = ?",
                    databaseManager.getTablePrefix()
            );

            ResultSet rs = databaseManager.executeQuery(checkSql, uuid.toString());

            if (!rs.next()) {
                // Create new account with starting balance
                String insertSql = String.format(
                        "INSERT INTO %seconomy (player_uuid, balance) VALUES (?, ?)",
                        databaseManager.getTablePrefix()
                );

                databaseManager.executeUpdate(insertSql, uuid.toString(),
                        configManager.getConfig().economy.startingBalance);

                balanceCache.put(uuid, configManager.getConfig().economy.startingBalance);
            } else {
                balanceCache.put(uuid, rs.getDouble("balance"));
            }

            rs.close();
        } catch (SQLException e) {
            LOGGER.error("Failed to ensure economy account", e);
        }
    }

    /**
     * Gets a player's balance.
     */
    public double getBalance(UUID uuid) {
        // Check cache first
        if (balanceCache.containsKey(uuid)) {
            return balanceCache.get(uuid);
        }

        if (databaseManager == null) return 0.0;

        try {
            String sql = String.format(
                    "SELECT balance FROM %seconomy WHERE player_uuid = ?",
                    databaseManager.getTablePrefix()
            );

            ResultSet rs = databaseManager.executeQuery(sql, uuid.toString());

            if (rs.next()) {
                double balance = rs.getDouble("balance");
                balanceCache.put(uuid, balance);
                rs.close();
                return balance;
            }

            rs.close();
        } catch (SQLException e) {
            LOGGER.error("Failed to get balance", e);
        }

        return 0.0;
    }

    /**
     * Sets a player's balance.
     */
    public boolean setBalance(UUID uuid, double amount) {
        if (amount < 0) return false;
        if (databaseManager == null) return false;

        try {
            String sql = String.format(
                    "UPDATE %seconomy SET balance = ? WHERE player_uuid = ?",
                    databaseManager.getTablePrefix()
            );

            databaseManager.executeUpdate(sql, amount, uuid.toString());
            balanceCache.put(uuid, amount);
            return true;
        } catch (SQLException e) {
            LOGGER.error("Failed to set balance", e);
            return false;
        }
    }

    /**
     * Adds money to a player's balance.
     */
    public boolean addBalance(UUID uuid, double amount) {
        if (amount <= 0) return false;

        double currentBalance = getBalance(uuid);
        return setBalance(uuid, currentBalance + amount);
    }

    /**
     * Removes money from a player's balance.
     */
    public boolean removeBalance(UUID uuid, double amount) {
        if (amount <= 0) return false;

        double currentBalance = getBalance(uuid);
        if (currentBalance < amount) return false; // Insufficient funds

        return setBalance(uuid, currentBalance - amount);
    }

    /**
     * Transfers money between two players.
     */
    public boolean transfer(UUID from, UUID to, double amount) {
        if (amount <= 0) return false;

        double fromBalance = getBalance(from);
        if (fromBalance < amount) return false; // Insufficient funds

        // Perform transaction
        if (removeBalance(from, amount)) {
            if (addBalance(to, amount)) {
                return true;
            } else {
                // Rollback if transfer to recipient fails
                addBalance(from, amount);
                return false;
            }
        }

        return false;
    }

    /**
     * Gets the top balances for leaderboard.
     */
    public List<EconomyEntry> getTopBalances(int limit) {
        List<EconomyEntry> entries = new ArrayList<>();

        if (databaseManager == null) return entries;

        try {
            String sql = String.format(
                    "SELECT p.username, e.balance FROM %seconomy e " +
                            "JOIN %splayers p ON e.player_uuid = p.uuid " +
                            "ORDER BY e.balance DESC LIMIT ?",
                    databaseManager.getTablePrefix(),
                    databaseManager.getTablePrefix()
            );

            ResultSet rs = databaseManager.executeQuery(sql, limit);

            while (rs.next()) {
                entries.add(new EconomyEntry(
                        rs.getString("username"),
                        rs.getDouble("balance")
                ));
            }

            rs.close();
        } catch (SQLException e) {
            LOGGER.error("Failed to get top balances", e);
        }

        return entries;
    }

    /**
     * Claims daily reward for a player.
     */
    public DailyRewardResult claimDailyReward(UUID uuid) {
        if (databaseManager == null) return DailyRewardResult.ERROR;

        try {
            String sql = String.format(
                    "SELECT last_daily FROM %seconomy WHERE player_uuid = ?",
                    databaseManager.getTablePrefix()
            );

            ResultSet rs = databaseManager.executeQuery(sql, uuid.toString());

            if (rs.next()) {
                Object lastDailyObj = rs.getObject("last_daily");
                long lastDaily = lastDailyObj != null ? rs.getLong("last_daily") : 0;

                // Check if 24 hours have passed
                long now = System.currentTimeMillis();
                long dayMs = 24 * 60 * 60 * 1000;

                if (now - lastDaily < dayMs) {
                    rs.close();
                    long remainingMs = dayMs - (now - lastDaily);
                    return new DailyRewardResult(false, remainingMs / 1000 / 60 / 60); // hours remaining
                }

                // Give reward
                double reward = configManager.getConfig().economy.dailyReward;
                addBalance(uuid, reward);

                // Update last daily
                String updateSql = String.format(
                        "UPDATE %seconomy SET last_daily = ? WHERE player_uuid = ?",
                        databaseManager.getTablePrefix()
                );
                databaseManager.executeUpdate(updateSql, now, uuid.toString());

                rs.close();
                return DailyRewardResult.SUCCESS;
            }

            rs.close();
        } catch (SQLException e) {
            LOGGER.error("Failed to claim daily reward", e);
        }

        return DailyRewardResult.ERROR;
    }

    /**
     * Formats a balance with currency symbol.
     */
    public String formatBalance(double balance) {
        ModConfig.EconomyConfig config = configManager.getConfig().economy;
        return String.format("%s%.2f", config.currencySymbol, balance);
    }

    /**
     * Represents an economy leaderboard entry.
     */
    public static class EconomyEntry {
        public final String username;
        public final double balance;

        public EconomyEntry(String username, double balance) {
            this.username = username;
            this.balance = balance;
        }
    }

    /**
     * Result of claiming daily reward.
     */
    public static class DailyRewardResult {
        public static final DailyRewardResult SUCCESS = new DailyRewardResult(true, 0);
        public static final DailyRewardResult ERROR = new DailyRewardResult(false, 0);

        public final boolean success;
        public final long hoursRemaining;

        public DailyRewardResult(boolean success, long hoursRemaining) {
            this.success = success;
            this.hoursRemaining = hoursRemaining;
        }
    }
}
