package dev.insane.memoryvillager.util;

import dev.insane.memoryvillager.MemoryVillager;
import org.bukkit.entity.Villager;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

public final class VillagerIdentity {

    private VillagerIdentity() {
    }

        public static String getOrCreateId(Villager villager) {
        if (villager == null || MemoryVillager.VILLAGER_ID_KEY == null) {
            return null;
        }

        PersistentDataContainer container = villager.getPersistentDataContainer();
        if (container == null) {
            return null;
        }

        String existing = container.get(MemoryVillager.VILLAGER_ID_KEY, PersistentDataType.STRING);
        if (existing != null && !existing.isEmpty()) {
            return existing;
        }

        String generated = UUID.randomUUID().toString();
        container.set(MemoryVillager.VILLAGER_ID_KEY, PersistentDataType.STRING, generated);
        return generated;
    }

        public static String getId(Villager villager) {
        if (villager == null || MemoryVillager.VILLAGER_ID_KEY == null) {
            return null;
        }

        PersistentDataContainer container = villager.getPersistentDataContainer();
        if (container == null) {
            return null;
        }

        return container.get(MemoryVillager.VILLAGER_ID_KEY, PersistentDataType.STRING);
    }

        public static boolean hasId(Villager villager) {
        return getId(villager) != null;
    }

        // Filters out NPC-backed villagers (Citizens, etc.) to only manage real villagers.
    public static boolean isManagedVillager(Villager villager) {
        if (villager == null || villager.getType() != EntityType.VILLAGER) {
            return false;
        }

        // Ignore entities marked as NPCs from Citizens and similar plugins.
        if (villager.hasMetadata("NPC")) {
            return false;
        }

        for (String tag : villager.getScoreboardTags()) {
            if (tag == null) {
                continue;
            }
            String normalized = tag.trim().toLowerCase();
            if ("npc".equals(normalized) || "citizens_npc".equals(normalized) || normalized.startsWith("citizens")) {
                return false;
            }
        }

        return true;
    }
}
