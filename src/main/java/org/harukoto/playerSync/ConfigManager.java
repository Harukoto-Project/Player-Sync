package org.harukoto.playerSync;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public class ConfigManager {
    private final JavaPlugin plugin;
    private String mysqlHost;
    private int mysqlPort;
    private String mysqlUsername;
    private String mysqlPassword;
    private String mysqlDatabase;
    private boolean mysqlUseSSL;
    private boolean readOnly;
    private UUID serverUUID;
    private int autoSyncInterval;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        FileConfiguration config = plugin.getConfig();

        mysqlHost = config.getString("mysql.host", "localhost");
        mysqlPort = config.getInt("mysql.port", 3306);
        mysqlUsername = config.getString("mysql.username", "root");
        mysqlPassword = config.getString("mysql.password", "password");
        mysqlDatabase = config.getString("mysql.database", "player_sync");
        mysqlUseSSL = config.getBoolean("mysql.useSSL", false);

        readOnly = config.getBoolean("settings.read-only", false);
        autoSyncInterval = config.getInt("settings.auto-sync-interval", 60);

        String uuidString = config.getString("settings.uuid", "");
        if (uuidString.isEmpty()) {
            serverUUID = UUID.randomUUID();
            config.set("settings.uuid", serverUUID.toString());
            plugin.saveConfig();
        } else {
            try {
                serverUUID = UUID.fromString(uuidString);
            } catch (IllegalArgumentException e) {
                serverUUID = UUID.randomUUID();
                config.set("settings.uuid", serverUUID.toString());
                plugin.saveConfig();
            }
        }
    }

    public String getMysqlHost() {
        return mysqlHost;
    }

    public int getMysqlPort() {
        return mysqlPort;
    }

    public String getMysqlUsername() {
        return mysqlUsername;
    }

    public String getMysqlPassword() {
        return mysqlPassword;
    }

    public String getMysqlDatabase() {
        return mysqlDatabase;
    }

    public boolean isMysqlUseSSL() {
        return mysqlUseSSL;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public UUID getServerUUID() {
        return serverUUID;
    }

    public int getAutoSyncInterval() {
        return autoSyncInterval;
    }
}

