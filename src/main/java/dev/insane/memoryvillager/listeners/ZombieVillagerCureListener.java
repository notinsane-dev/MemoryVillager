package dev.insane.memoryvillager.listeners;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ZombieVillagerCureListener implements Listener {

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityTransform(EntityTransformEvent event) {
        if (event.getTransformReason() != EntityTransformEvent.TransformReason.CURED) {
            return;
        }

        Entity original = event.getEntity();
        Entity transformed = event.getTransformedEntity();
        if (!(original instanceof ZombieVillager) || !(transformed instanceof Villager)) {
            return;
        }

        ZombieVillager zombieVillager = (ZombieVillager) original;
        Villager villager = (Villager) transformed;

        PersistentDataContainer zombieContainer = zombieVillager.getPersistentDataContainer();
        if (zombieContainer == null || dev.insane.memoryvillager.MemoryVillager.VILLAGER_ID_KEY == null) {
            return;
        }

        String id = zombieContainer.get(dev.insane.memoryvillager.MemoryVillager.VILLAGER_ID_KEY, PersistentDataType.STRING);
        if (id != null && villager.getPersistentDataContainer() != null) {
            villager.getPersistentDataContainer().set(dev.insane.memoryvillager.MemoryVillager.VILLAGER_ID_KEY, PersistentDataType.STRING, id);
        }
    }
}
