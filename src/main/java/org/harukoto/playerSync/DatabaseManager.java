package org.harukoto.playerSync;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class DatabaseManager {
    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final MessagesManager messagesManager;
    private HikariDataSource dataSource;

    public DatabaseManager(JavaPlugin plugin, ConfigManager configManager, MessagesManager messagesManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messagesManager = messagesManager;
        initializeDatabase();
    }

    private void initializeDatabase() {
        HikariConfig config = new HikariConfig();
        String jdbcUrl = String.format("jdbc:mysql://%s:%d/%s?useSSL=%s&allowPublicKeyRetrieval=true&serverTimezone=Asia/Tokyo&useUnicode=true&characterEncoding=UTF-8", 
            configManager.getMysqlHost(),
            configManager.getMysqlPort(),
            configManager.getMysqlDatabase(),
            configManager.isMysqlUseSSL());
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(configManager.getMysqlUsername());
        config.setPassword(configManager.getMysqlPassword());
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);
        config.setLeakDetectionThreshold(60000);

        try {
            plugin.getLogger().info(messagesManager.getMessage("database.connection-attempting", "host", configManager.getMysqlHost(), "port", String.valueOf(configManager.getMysqlPort()), "database", configManager.getMysqlDatabase()));
            dataSource = new HikariDataSource(config);
            dataSource.getConnection().close();
            createTable();
            plugin.getLogger().info(messagesManager.getMessage("database.connection-established"));
        } catch (Exception e) {
            plugin.getLogger().severe(messagesManager.getMessage("database.connection-failed", "error", e.getMessage()));
            plugin.getLogger().severe(messagesManager.getMessage("database.connection-details", "host", configManager.getMysqlHost(), "port", String.valueOf(configManager.getMysqlPort()), "database", configManager.getMysqlDatabase(), "user", configManager.getMysqlUsername()));
            e.printStackTrace();
        }
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS player_sync (" +
                "uuid VARCHAR(36) PRIMARY KEY," +
                "inventory BLOB," +
                "enderchest BLOB," +
                "last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ")";
        
        try (Connection connection = getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
            plugin.getLogger().info(messagesManager.getMessage("database.table-created"));
        } catch (SQLException e) {
            plugin.getLogger().severe(messagesManager.getMessage("database.table-creation-failed", "error", e.getMessage()));
            e.printStackTrace();
        }
    }

    public Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException(messagesManager.getMessage("database.datasource-not-initialized"));
        }
        return dataSource.getConnection();
    }

    public void close() {
        if (dataSource != null) {
            dataSource.close();
            plugin.getLogger().info(messagesManager.getMessage("database.connection-closed"));
        }
    }
}

