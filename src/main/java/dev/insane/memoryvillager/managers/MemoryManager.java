package dev.insane.memoryvillager.managers;

import dev.insane.memoryvillager.models.VillagerData;
import dev.insane.memoryvillager.storage.SQLiteStorage;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MemoryManager {

    private final Map<UUID, VillagerData> cache;
    private final SQLiteStorage storage;
    private final JavaPlugin plugin;

        public MemoryManager(SQLiteStorage storage, JavaPlugin plugin) {
        this.storage = storage;
        this.plugin = plugin;
        this.cache = new ConcurrentHashMap<>();
    }

        public void loadAll() {
        cache.clear();
        for (VillagerData data : storage.loadAll()) {
            cache.put(data.getVillagerUUID(), data);
        }
        plugin.getLogger().info("Loaded " + cache.size() + " villagers from database");
    }

        public VillagerData getVillagerData(UUID villagerUUID) {
        return cache.computeIfAbsent(villagerUUID, uuid -> new VillagerData(uuid));
    }

        public void recordTrade(UUID villagerUUID, UUID playerUUID) {
        VillagerData data = getVillagerData(villagerUUID);
        synchronized (data) {
            data.incrementTrade(playerUUID);
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () ->
                storage.saveVillagerData(data)
        );
    }

        public void nameVillager(UUID villagerUUID, String name) {
        VillagerData data = getVillagerData(villagerUUID);
        synchronized (data) {
            data.setCustomName(name);
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () ->
                storage.saveVillagerData(data)
        );
    }

        public void resetVillager(UUID villagerUUID) {
        cache.remove(villagerUUID);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            storage.deleteVillagerData(villagerUUID);
            plugin.getLogger().info("Reset memory for villager: " + villagerUUID);
        });
    }

        public void saveAll() {
        for (VillagerData data : cache.values()) {
            storage.saveVillagerData(data);
        }
        plugin.getLogger().info("Saved " + cache.size() + " villagers to database");
    }

        public boolean isKnownVillager(UUID villagerUUID) {
        return cache.containsKey(villagerUUID);
    }

        public Collection<VillagerData> getAllVillagerData() {
        return cache.values();
    }

}
