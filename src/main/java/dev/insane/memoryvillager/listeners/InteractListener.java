package dev.insane.memoryvillager.listeners;

import dev.insane.memoryvillager.MemoryVillager;
import dev.insane.memoryvillager.managers.DialogueManager;
import dev.insane.memoryvillager.managers.MemoryManager;
import dev.insane.memoryvillager.models.VillagerData;
import dev.insane.memoryvillager.util.CompatibilityUtil;
import dev.insane.memoryvillager.util.VillagerIdentity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InteractListener implements Listener {

    private final MemoryManager memoryManager;
    private final DialogueManager dialogueManager;
    private final Map<UUID, Long> dialogueCooldown;

        public InteractListener(MemoryManager memoryManager, DialogueManager dialogueManager) {
        this.memoryManager = memoryManager;
        this.dialogueManager = dialogueManager;
        this.dialogueCooldown = new HashMap<>();
    }

        @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        try {
            if (!(event.getRightClicked() instanceof Villager)) {
                return;
            }

            if (event.getHand() != EquipmentSlot.HAND) {
                return;
            }

            Villager villager = (Villager) event.getRightClicked();
            if (!VillagerIdentity.isManagedVillager(villager)) {
                return;
            }
            Player player = event.getPlayer();

            if (player == null) {
                return;
            }

            if (!MemoryVillager.isDialogueEnabled()) {
                return;
            }

            UUID playerUUID = player.getUniqueId();
            String villagerId = VillagerIdentity.getOrCreateId(villager);
            if (villagerId == null) {
                return;
            }

            UUID villagerUUID = UUID.fromString(villagerId);

            Long lastDialogueTime = dialogueCooldown.get(playerUUID);
            long cooldownMs = Math.max(0L, MemoryVillager.getDialogueCooldownSeconds()) * 1000L;
            if (lastDialogueTime != null && System.currentTimeMillis() - lastDialogueTime < cooldownMs) {
                return; // Still on cooldown
            }

            dialogueCooldown.put(playerUUID, System.currentTimeMillis());

            VillagerData data = memoryManager.getVillagerData(villagerUUID);
            String dialogue = dialogueManager.getDialogue(data, playerUUID);

            if (MemoryVillager.showDialogueInChat()) {
                String villagerName = data.getCustomName() != null ? data.getCustomName() : "Villager";
                String formattedDialogue = "§6§l[" + villagerName + "]§r §7" + dialogue;
                player.sendMessage(formattedDialogue);
            }

            String actionbarMessage;
            if (data.isFirstMeeting(playerUUID)) {
                actionbarMessage = "§7You have never traded with this villager.";
            } else {
                int tradeCount = data.getTradeCount(playerUUID);
                int discountPercent = data.getDiscountPercent(playerUUID);
                long lastInteractionTime = data.getLastInteraction(playerUUID);
                String timeAgo = getTimeAgo(lastInteractionTime);

                actionbarMessage = "§6Trades: §e" + tradeCount + " §8| §6Loyalty Discount: §a" + discountPercent + "%§8 | §6Last seen: §e" + timeAgo;
            }

            if (MemoryVillager.showDialogueActionBar()) {
                CompatibilityUtil.sendActionBar(player, actionbarMessage);
            }

        } catch (Exception e) {
        }
    }

        @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        try {
            if (!(event.getDamager() instanceof Player) || !(event.getEntity() instanceof Villager)) {
                return;
            }

            Player player = (Player) event.getDamager();
            Villager villager = (Villager) event.getEntity();

            if (!VillagerIdentity.isManagedVillager(villager)) {
                return;
            }

            String villagerId = VillagerIdentity.getOrCreateId(villager);
            if (villagerId == null) {
                return;
            }

            UUID villagerUUID = UUID.fromString(villagerId);
            UUID playerUUID = player.getUniqueId();

            VillagerData data = memoryManager.getVillagerData(villagerUUID);
            int tradeCount = data.getTradeCount(playerUUID);

            if (tradeCount >= 10) {
                player.sendMessage("§c§lWarning! §rYou are attacking a villager who knows you. Your reputation will suffer!");

                if (tradeCount >= 50) {
                    event.setCancelled(true);
                }
            }

        } catch (Exception e) {
        }
    }

        private String getTimeAgo(long timestamp) {
        if (timestamp == 0) {
            return "never";
        }

        long diff = System.currentTimeMillis() - timestamp;

        if (diff < 60000L) {
            return "just now";
        } else if (diff < 3600000L) {
            long minutes = diff / 60000L;
            return minutes + " minute" + (minutes == 1 ? "" : "s") + " ago";
        } else if (diff < 86400000L) {
            long hours = diff / 3600000L;
            return hours + " hour" + (hours == 1 ? "" : "s") + " ago";
        } else {
            long days = diff / 86400000L;
            return days + " day" + (days == 1 ? "" : "s") + " ago";
        }
    }

        public void cleanupCooldowns() {
        long currentTime = System.currentTimeMillis();
        long cooldownMs = Math.max(0L, MemoryVillager.getDialogueCooldownSeconds()) * 1000L;
        long expiryMs = Math.max(10000L, cooldownMs * 2L);
        dialogueCooldown.entrySet().removeIf(entry -> currentTime - entry.getValue() > expiryMs);
    }

}
