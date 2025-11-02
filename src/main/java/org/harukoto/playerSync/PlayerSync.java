package org.harukoto.playerSync;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

public final class PlayerSync extends JavaPlugin implements Listener {

    private ConfigManager configManager;
    private MessagesManager messagesManager;
    private DatabaseManager databaseManager;
    private PlayerDataSync playerDataSync;
    private int syncTaskId;

    @Override
    public void onEnable() {
        configManager = new ConfigManager(this);
        messagesManager = new MessagesManager(this);
        
        try {
            System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8.name()));
            System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8.name()));
        } catch (UnsupportedEncodingException e) {
            getLogger().warning(messagesManager.getMessage("plugin.encoding-setup-failed", "error", e.getMessage()));
        }
        
        databaseManager = new DatabaseManager(this, configManager, messagesManager);
        playerDataSync = new PlayerDataSync(this, databaseManager, configManager, messagesManager);

        getServer().getPluginManager().registerEvents(this, this);

        int interval = configManager.getAutoSyncInterval() * 20;
        syncTaskId = Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> {
            Bukkit.getScheduler().runTask(this, () -> {
                playerDataSync.syncAllPlayers();
            });
        }, interval, interval).getTaskId();

        getLogger().info(messagesManager.getMessage("plugin.enabled"));
        getLogger().info(messagesManager.getMessage("plugin.server-uuid", "uuid", configManager.getServerUUID().toString()));
        getLogger().info(messagesManager.getMessage("plugin.read-only-mode", "readOnly", String.valueOf(configManager.isReadOnly())));
        getLogger().info(messagesManager.getMessage("plugin.auto-sync-interval", "interval", String.valueOf(configManager.getAutoSyncInterval())));
    }

    @Override
    public void onDisable() {
        if (syncTaskId != 0) {
            Bukkit.getScheduler().cancelTask(syncTaskId);
        }

        playerDataSync.syncAllPlayers();

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        getLogger().info(messagesManager.getMessage("plugin.disabled"));
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        playerDataSync.loadPlayerData(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        playerDataSync.savePlayerData(player);
    }
}
