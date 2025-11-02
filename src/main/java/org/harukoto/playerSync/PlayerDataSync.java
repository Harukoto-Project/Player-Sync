package org.harukoto.playerSync;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;

public class PlayerDataSync {
    private final JavaPlugin plugin;
    private final DatabaseManager databaseManager;
    private final ConfigManager configManager;
    private final MessagesManager messagesManager;

    public PlayerDataSync(JavaPlugin plugin, DatabaseManager databaseManager, ConfigManager configManager, MessagesManager messagesManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.configManager = configManager;
        this.messagesManager = messagesManager;
    }

    public void savePlayerData(Player player) {
        if (configManager.isReadOnly()) {
            return;
        }

        UUID uuid = player.getUniqueId();
        
        ItemStack[] inventoryContents = player.getInventory().getContents();
        byte[] inventoryData = serializeInventory(inventoryContents);
        byte[] enderchestData = serializeInventory(player.getEnderChest().getContents());

        String sql = "INSERT INTO player_sync (uuid, inventory, enderchest) VALUES (?, ?, ?) " +
                    "ON DUPLICATE KEY UPDATE inventory = ?, enderchest = ?, last_updated = CURRENT_TIMESTAMP";

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection connection = databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                
                statement.setString(1, uuid.toString());
                statement.setBytes(2, inventoryData);
                statement.setBytes(3, enderchestData);
                statement.setBytes(4, inventoryData);
                statement.setBytes(5, enderchestData);

                statement.executeUpdate();
                plugin.getLogger().fine(messagesManager.getMessage("player-data.save-success", 
                    "player", player.getName(), "uuid", uuid.toString()));
            } catch (SQLException e) {
                plugin.getLogger().severe(messagesManager.getMessage("player-data.save-failed", "error", e.getMessage()));
                e.printStackTrace();
            }
        });
    }

    public void loadPlayerData(Player player) {
        UUID uuid = player.getUniqueId();

        String sql = "SELECT inventory, enderchest FROM player_sync WHERE uuid = ?";

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection connection = databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                
                statement.setString(1, uuid.toString());

                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        byte[] inventoryData = resultSet.getBytes("inventory");
                        byte[] enderchestData = resultSet.getBytes("enderchest");

                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (inventoryData != null && inventoryData.length > 0) {
                                ItemStack[] inventory = deserializeInventory(inventoryData);
                                if (inventory != null) {
                                    int expectedSize = player.getInventory().getContents().length;
                                    if (inventory.length == expectedSize) {
                                        player.getInventory().setContents(inventory);
                                    } else {
                                        plugin.getLogger().warning(messagesManager.getMessage("player-data.inventory-size-mismatch", "expected", String.valueOf(expectedSize), "actual", String.valueOf(inventory.length)));
                                        
                                        if (inventory.length > expectedSize) {
                                            ItemStack[] correctedInventory = new ItemStack[expectedSize];
                                            System.arraycopy(inventory, 0, correctedInventory, 0, expectedSize);
                                            player.getInventory().setContents(correctedInventory);
                                            plugin.getLogger().info(messagesManager.getMessage("player-data.inventory-size-corrected", "size", String.valueOf(expectedSize)));
                                        } else if (inventory.length > 0) {
                                            ItemStack[] correctedInventory = new ItemStack[expectedSize];
                                            System.arraycopy(inventory, 0, correctedInventory, 0, inventory.length);
                                            player.getInventory().setContents(correctedInventory);
                                            plugin.getLogger().info(messagesManager.getMessage("player-data.inventory-size-corrected-expanded", "expected", String.valueOf(expectedSize), "actual", String.valueOf(inventory.length)));
                                        } else {
                                            player.getInventory().setContents(inventory);
                                            plugin.getLogger().info(messagesManager.getMessage("player-data.inventory-applied", "size", String.valueOf(inventory.length)));
                                        }
                                    }
                                } else {
                                    plugin.getLogger().warning(messagesManager.getMessage("player-data.inventory-deserialize-old-format"));
                                }
                            }

                            if (enderchestData != null && enderchestData.length > 0) {
                                ItemStack[] enderchest = deserializeInventory(enderchestData);
                                if (enderchest != null) {
                                    if (enderchest.length == 27) {
                                        player.getEnderChest().setContents(enderchest);
                                    } else {
                                        plugin.getLogger().warning(messagesManager.getMessage("player-data.enderchest-invalid-size", "size", String.valueOf(enderchest.length)));
                                        plugin.getLogger().warning(messagesManager.getMessage("player-data.enderchest-data-details", "dataSize", String.valueOf(enderchestData.length), "size", String.valueOf(enderchest.length)));
                                        
                                        if (enderchest.length > 27) {
                                            ItemStack[] correctedEnderchest = new ItemStack[27];
                                            System.arraycopy(enderchest, 0, correctedEnderchest, 0, 27);
                                            player.getEnderChest().setContents(correctedEnderchest);
                                            plugin.getLogger().info(messagesManager.getMessage("player-data.enderchest-size-corrected"));
                                        } else if (enderchest.length > 0) {
                                            ItemStack[] correctedEnderchest = new ItemStack[27];
                                            System.arraycopy(enderchest, 0, correctedEnderchest, 0, enderchest.length);
                                            player.getEnderChest().setContents(correctedEnderchest);
                                            plugin.getLogger().info(messagesManager.getMessage("player-data.enderchest-size-corrected-expanded", "size", String.valueOf(enderchest.length)));
                                        }
                                    }
                                } else {
                                    plugin.getLogger().warning(messagesManager.getMessage("player-data.enderchest-deserialize-old-format"));
                                }
                            }

                            plugin.getLogger().fine(messagesManager.getMessage("player-data.load-success", 
                                "player", player.getName(), "uuid", uuid.toString()));
                        });
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe(messagesManager.getMessage("player-data.load-failed", "error", e.getMessage()));
                e.printStackTrace();
            }
        });
    }

    private byte[] serializeInventory(ItemStack[] items) {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            YamlConfiguration yaml = new YamlConfiguration();
            
            outputStream.write(intToByteArray(items.length));
            for (int i = 0; i < items.length; i++) {
                ItemStack item = items[i];
                if (item == null) {
                    outputStream.write(intToByteArray(0));
                } else {
                    Map<String, Object> serialized = item.serialize();
                    yaml.set("item", serialized);
                    String itemYaml = yaml.saveToString();
                    byte[] itemBytes = itemYaml.getBytes(StandardCharsets.UTF_8);
                    outputStream.write(intToByteArray(itemBytes.length));
                    outputStream.write(itemBytes);
                    yaml = new YamlConfiguration();
                }
            }

            return outputStream.toByteArray();
        } catch (IOException e) {
            plugin.getLogger().severe(messagesManager.getMessage("inventory.serialize-failed", "error", e.getMessage()));
            e.printStackTrace();
            return new byte[0];
        }
    }

    private ItemStack[] deserializeInventory(byte[] bytes) {
        try {
            if (bytes == null || bytes.length == 0) {
                return null;
            }

            if (bytes.length < 4) {
                plugin.getLogger().warning(messagesManager.getMessage("inventory.data-too-short", "size", String.valueOf(bytes.length)));
                return null;
            }

            int offset = 0;

            int length = byteArrayToInt(bytes, offset);
            
            if (length < 0 || length > 50) {
                plugin.getLogger().warning(messagesManager.getMessage("inventory.size-invalid", "length", String.valueOf(length), "dataSize", String.valueOf(bytes.length)));
                return null;
            }

            offset += 4;

            ItemStack[] items = new ItemStack[length];
            for (int i = 0; i < length; i++) {
                if (offset + 4 > bytes.length) {
                    plugin.getLogger().warning(messagesManager.getMessage("inventory.data-end-reached", "index", String.valueOf(i), "total", String.valueOf(length), "offset", String.valueOf(offset), "dataSize", String.valueOf(bytes.length)));
                    break;
                }

                int itemLength = byteArrayToInt(bytes, offset);
                offset += 4;

                if (itemLength == 0) {
                    items[i] = null;
                } else {
                    if (offset + itemLength > bytes.length) {
                        plugin.getLogger().warning(messagesManager.getMessage("inventory.item-data-overflow", "index", String.valueOf(i), "itemSize", String.valueOf(itemLength), "offset", String.valueOf(offset), "dataSize", String.valueOf(bytes.length)));
                        break;
                    }

                    byte[] itemBytes = new byte[itemLength];
                    System.arraycopy(bytes, offset, itemBytes, 0, itemLength);
                    offset += itemLength;
                    String itemYaml = new String(itemBytes, StandardCharsets.UTF_8);
                    try {
                        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(itemYaml));
                        ConfigurationSection section = yaml.getConfigurationSection("item");
                        if (section != null) {
                            Map<String, Object> serialized = section.getValues(false);
                            items[i] = ItemStack.deserialize(serialized);
                        } else {
                            items[i] = null;
                        }
                    } catch (Exception e) {
                        plugin.getLogger().warning(messagesManager.getMessage("inventory.item-deserialize-failed", "error", e.getMessage()));
                        items[i] = null;
                    }
                }
            }

            return items;
        } catch (Exception e) {
            plugin.getLogger().severe(messagesManager.getMessage("inventory.deserialize-failed", "error", e.getMessage()));
            e.printStackTrace();
            return null;
        }
    }

    private byte[] intToByteArray(int value) {
        return new byte[] {
            (byte)(value >>> 24),
            (byte)(value >>> 16),
            (byte)(value >>> 8),
            (byte)value
        };
    }

    private int byteArrayToInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFF) << 24) |
               ((bytes[offset + 1] & 0xFF) << 16) |
               ((bytes[offset + 2] & 0xFF) << 8) |
               (bytes[offset + 3] & 0xFF);
    }

    public void syncAllPlayers() {
        if (configManager.isReadOnly()) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            savePlayerData(player);
        }
    }
}

