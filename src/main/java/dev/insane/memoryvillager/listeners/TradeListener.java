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
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.MerchantInventory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

public class TradeListener implements Listener {

    private final MemoryManager memoryManager;
    private final DialogueManager dialogueManager;
    // Prevents trade overcounting from duplicate event firings within 250ms window.
    private final Map<UUID, Long> tradeDedupe;
    private static final Logger logger = Logger.getLogger("MemoryVillager");
    private static volatile long lastWarningAt = 0L;

        public TradeListener(MemoryManager memoryManager, DialogueManager dialogueManager) {
        this.memoryManager = memoryManager;
        this.dialogueManager = dialogueManager;
        this.tradeDedupe = new HashMap<>();
    }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        try {
            if (!(event.getWhoClicked() instanceof Player)) {
                return;
            }

            if (event.getRawSlot() != 2) {
                return;
            }

            if (event.getView() == null || event.getView().getTopInventory() == null) {
                return;
            }

            Inventory top = event.getView().getTopInventory();
            if (!(top instanceof MerchantInventory)) {
                return;
            }

            MerchantInventory merchantInventory = (MerchantInventory) top;
            if (!(merchantInventory.getMerchant() instanceof Villager)) {
                return;
            }

            Player player = (Player) event.getWhoClicked();
            Villager villager = (Villager) merchantInventory.getMerchant();
            if (!VillagerIdentity.isManagedVillager(villager)) {
                return;
            }
            processTrade(player, villager, merchantInventory.getSelectedRecipeIndex());
        } catch (Exception e) {
            logWarningRateLimited("Discount failed: " + e.getClass().getName() + ": " + e.getMessage());
        }
    }

        @EventHandler(priority = EventPriority.MONITOR)
    public void onVillagerAcquireTrade(VillagerAcquireTradeEvent event) {
    }

        private void processTrade(Player player, Villager villager, int recipeIndex) {
        if (player == null || villager == null || !player.isOnline() || !villager.isValid() || !VillagerIdentity.isManagedVillager(villager)) {
            return;
        }

        String villagerId = VillagerIdentity.getOrCreateId(villager);
        if (villagerId == null) {
            return;
        }

        UUID villagerUUID = UUID.fromString(villagerId);
        UUID playerUUID = player.getUniqueId();

        long now = System.currentTimeMillis();
        Long last = tradeDedupe.get(playerUUID);
        if (last != null && now - last < 250L) {
            return;
        }
        tradeDedupe.put(playerUUID, now);

        memoryManager.recordTrade(villagerUUID, playerUUID);
        VillagerData data = memoryManager.getVillagerData(villagerUUID);

        if (MemoryVillager.isDialogueEnabled()) {
            String dialogue = dialogueManager.getDialogue(data, playerUUID);
            if (MemoryVillager.showDialogueInChat()) {
                String villagerName = data.getCustomName() != null ? data.getCustomName() : "Villager";
                String formattedDialogue = "§8§o[" + villagerName + "] §7§o" + dialogue;
                player.sendMessage(formattedDialogue);
            }
        }

        int tradeCount = data.getTradeCount(playerUUID);
        int discountPercent = data.getDiscountPercent(playerUUID);
        double discount = data.getDiscount(playerUUID);
        String actionBar = "§6Trades with this villager: §e" + tradeCount + " §6| Discount: §a" + discountPercent + "%";
        if (discount > 0.0) {
            int[] pricePreview = CompatibilityUtil.getDiscountPricePreview(villager, recipeIndex, discount);
            if (pricePreview != null) {
                actionBar += " §6| Price: §c" + pricePreview[0] + "§6->§a" + pricePreview[1];
            }
        }
        if (MemoryVillager.isDialogueEnabled() && MemoryVillager.showDialogueActionBar()) {
            CompatibilityUtil.sendActionBar(player, actionBar);
        }

        if (discount > 0.0) {
            boolean success = CompatibilityUtil.applyDiscount(villager, recipeIndex, discount);
            if (!success) {
                logWarningRateLimited("Discount application skipped due to API compatibility or invalid recipe state.");
            }
        }
    }

    private void logWarningRateLimited(String message) {
        long now = System.currentTimeMillis();
        if (now - lastWarningAt < 10000L) {
            return;
        }
        lastWarningAt = now;
        logger.warning(message);
    }

}
