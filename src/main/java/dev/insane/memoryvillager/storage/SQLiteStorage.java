package dev.insane.memoryvillager.storage;

import dev.insane.memoryvillager.models.VillagerData;
import dev.insane.memoryvillager.MemoryVillager;
import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.logging.Logger;

public class SQLiteStorage {

    private Connection connection;
    private File dbFile;
    private static final Logger logger = Logger.getLogger("MemoryVillager");

        public SQLiteStorage(File dataFolder) {
        this.dbFile = new File(dataFolder, MemoryVillager.getDatabaseName());
    }

        public synchronized void init() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found", e);
        }

        connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getPath());

        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA journal_mode=WAL");

            stmt.execute("CREATE TABLE IF NOT EXISTS villager_memory (" +
                    "villager_uuid TEXT NOT NULL," +
                    "player_uuid TEXT NOT NULL," +
                    "trade_count INTEGER DEFAULT 0," +
                    "last_interaction LONG DEFAULT 0," +
                    "discount REAL DEFAULT 0.0," +
                    "PRIMARY KEY (villager_uuid, player_uuid)" +
                    ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS villager_names (" +
                    "villager_uuid TEXT PRIMARY KEY," +
                    "custom_name TEXT NOT NULL" +
                    ")");
        }

        logger.info("MemoryVillager database initialized");
    }

        public synchronized void saveVillagerData(VillagerData data) {
        if (data.getVillagerUUID() == null) {
            logger.warning("Cannot save VillagerData with null UUID");
            return;
        }

        String deleteMem = "DELETE FROM villager_memory WHERE villager_uuid = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(deleteMem)) {
            pstmt.setString(1, data.getVillagerUUID().toString());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            logger.severe("Failed to clear old villager memory records: " + e.getMessage());
        }

        String insertMem = "INSERT OR REPLACE INTO villager_memory (villager_uuid, player_uuid, trade_count, last_interaction, discount) VALUES (?, ?, ?, ?, ?)";
        Map<UUID, Integer> tradeCounts = data.getPlayerTradeCounts() != null ? new HashMap<>(data.getPlayerTradeCounts()) : Collections.emptyMap();
        Map<UUID, Long> lastInteractions = data.getLastInteraction() != null ? new HashMap<>(data.getLastInteraction()) : Collections.emptyMap();
        Map<UUID, Double> discounts = data.getDiscountMap() != null ? new HashMap<>(data.getDiscountMap()) : Collections.emptyMap();

        try (PreparedStatement pstmt = connection.prepareStatement(insertMem)) {
            for (Map.Entry<UUID, Integer> entry : tradeCounts.entrySet()) {
                UUID playerUUID = entry.getKey();
                pstmt.setString(1, data.getVillagerUUID().toString());
                pstmt.setString(2, playerUUID.toString());
                pstmt.setInt(3, entry.getValue());
                pstmt.setLong(4, lastInteractions.getOrDefault(playerUUID, 0L));
                pstmt.setDouble(5, discounts.getOrDefault(playerUUID, 0.0));
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        } catch (SQLException e) {
            logger.severe("Failed to save villager memory records: " + e.getMessage());
        }

        String deleteName = "DELETE FROM villager_names WHERE villager_uuid = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(deleteName)) {
            pstmt.setString(1, data.getVillagerUUID().toString());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            logger.severe("Failed to clear old villager name: " + e.getMessage());
        }

        if (data.getCustomName() != null) {
            String insertName = "INSERT OR REPLACE INTO villager_names (villager_uuid, custom_name) VALUES (?, ?)";
            try (PreparedStatement pstmt = connection.prepareStatement(insertName)) {
                pstmt.setString(1, data.getVillagerUUID().toString());
                pstmt.setString(2, data.getCustomName());
                pstmt.executeUpdate();
            } catch (SQLException e) {
                logger.severe("Failed to save villager name: " + e.getMessage());
            }
        }
    }

        public synchronized VillagerData loadVillagerData(UUID villagerUUID) {
        VillagerData data = new VillagerData(villagerUUID);

        String selectMem = "SELECT player_uuid, trade_count, last_interaction, discount FROM villager_memory WHERE villager_uuid = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(selectMem)) {
            pstmt.setString(1, villagerUUID.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    UUID playerUUID = UUID.fromString(rs.getString("player_uuid"));
                    int tradeCount = rs.getInt("trade_count");
                    long lastInteraction = rs.getLong("last_interaction");
                    double discount = rs.getDouble("discount");

                    data.getPlayerTradeCounts().put(playerUUID, tradeCount);
                    data.getLastInteraction().put(playerUUID, lastInteraction);
                    data.getDiscountMap().put(playerUUID, discount);
                }
            }
        } catch (SQLException e) {
            logger.severe("Failed to load villager memory records: " + e.getMessage());
        }

        String selectName = "SELECT custom_name FROM villager_names WHERE villager_uuid = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(selectName)) {
            pstmt.setString(1, villagerUUID.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    data.setCustomName(rs.getString("custom_name"));
                }
            }
        } catch (SQLException e) {
            logger.severe("Failed to load villager name: " + e.getMessage());
        }

        return data;
    }

        public synchronized List<VillagerData> loadAll() {
        List<VillagerData> allData = new ArrayList<>();
        String selectUUIDs = "SELECT villager_uuid FROM villager_memory UNION SELECT villager_uuid FROM villager_names";

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(selectUUIDs)) {
            while (rs.next()) {
                UUID villagerUUID = UUID.fromString(rs.getString("villager_uuid"));
                allData.add(loadVillagerData(villagerUUID));
            }
        } catch (SQLException e) {
            logger.severe("Failed to load all villager data: " + e.getMessage());
        }

        return allData;
    }

        public synchronized void deleteVillagerData(UUID villagerUUID) {
        String deleteMem = "DELETE FROM villager_memory WHERE villager_uuid = ?";
        String deleteName = "DELETE FROM villager_names WHERE villager_uuid = ?";

        try (PreparedStatement pstmt1 = connection.prepareStatement(deleteMem)) {
            pstmt1.setString(1, villagerUUID.toString());
            pstmt1.executeUpdate();
        } catch (SQLException e) {
            logger.severe("Failed to delete villager memory records: " + e.getMessage());
        }

        try (PreparedStatement pstmt2 = connection.prepareStatement(deleteName)) {
            pstmt2.setString(1, villagerUUID.toString());
            pstmt2.executeUpdate();
        } catch (SQLException e) {
            logger.severe("Failed to delete villager name: " + e.getMessage());
        }
    }

        public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed");
            }
        } catch (SQLException e) {
            logger.severe("Failed to close database connection: " + e.getMessage());
        }
    }

}
