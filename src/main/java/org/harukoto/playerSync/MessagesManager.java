package org.harukoto.playerSync;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class MessagesManager {
    private final JavaPlugin plugin;
    private FileConfiguration messages;

    public MessagesManager(JavaPlugin plugin) {
        this.plugin = plugin;
        loadMessages();
    }

    public void loadMessages() {
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        try (FileInputStream fis = new FileInputStream(messagesFile);
             InputStreamReader reader = new InputStreamReader(fis, StandardCharsets.UTF_8)) {
            messages = YamlConfiguration.loadConfiguration(reader);
        } catch (Exception e) {
            plugin.getLogger().warning("UTF-8でファイルを読み込めませんでした。デフォルトエンコーディングで再試行します。");
            messages = YamlConfiguration.loadConfiguration(messagesFile);
        }
        
        InputStream defConfigStream = plugin.getResource("messages.yml");
        if (defConfigStream != null) {
            try (InputStreamReader reader = new InputStreamReader(defConfigStream, StandardCharsets.UTF_8)) {
                YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(reader);
                messages.setDefaults(defConfig);
            } catch (Exception e) {
                String errorMsg = messages.getString("messages.resource-load-failed", "リソースファイルの読み込みに失敗しました: {error}");
                plugin.getLogger().warning(errorMsg.replace("{error}", e.getMessage()));
            }
        }
    }

    public void reloadMessages() {
        loadMessages();
    }

    public String getMessage(String path) {
        String defaultMsg = messages.getString("messages.message-not-found", "メッセージが見つかりません: {path}");
        return messages.getString(path, defaultMsg.replace("{path}", path));
    }

    public String getMessage(String path, String... replacements) {
        String message = getMessage(path);
        if (replacements.length % 2 != 0) {
            return message;
        }

        for (int i = 0; i < replacements.length; i += 2) {
            message = message.replace("{" + replacements[i] + "}", replacements[i + 1]);
        }

        return message;
    }

    public FileConfiguration getMessages() {
        return messages;
    }
}

