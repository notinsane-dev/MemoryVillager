package dev.insane.memoryvillager.models;

import dev.insane.memoryvillager.MemoryVillager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VillagerData {

    private UUID villagerUUID;
    private String customName;
    private Map<UUID, Integer> playerTradeCounts;
    private Map<UUID, Long> lastInteraction;
    private Map<UUID, Double> discountMap;

        public VillagerData() {
        this.playerTradeCounts = new HashMap<>();
        this.lastInteraction = new HashMap<>();
        this.discountMap = new HashMap<>();
        this.customName = null;
    }

        public VillagerData(UUID villagerUUID) {
        this();
        this.villagerUUID = villagerUUID;
    }

        public void incrementTrade(UUID playerUUID) {
        int currentCount = playerTradeCounts.getOrDefault(playerUUID, 0);
        playerTradeCounts.put(playerUUID, currentCount + 1);
        lastInteraction.put(playerUUID, System.currentTimeMillis());
        discountMap.put(playerUUID, calculateDiscount(playerUUID));
    }

        // Calculates layered discount: tier = trades / tradesPerTier, max capped by config.
    private double calculateDiscount(UUID playerUUID) {
        if (!MemoryVillager.isDiscountEnabled()) {
            return 0.0;
        }

        int tradeCount = playerTradeCounts.getOrDefault(playerUUID, 0);
        int tradesPerTier = Math.max(1, MemoryVillager.getTradesPerTier());
        double discountPerTier = Math.max(0, MemoryVillager.getDiscountPerTier()) / 100.0;
        double maxDiscount = Math.max(0, MemoryVillager.getMaxDiscount()) / 100.0;

        double discount = (tradeCount / tradesPerTier) * discountPerTier;
        return Math.max(0.0, Math.min(discount, maxDiscount));
    }

        public double getDiscount(UUID playerUUID) {
        return discountMap.getOrDefault(playerUUID, 0.0);
    }

        public int getDiscountPercent(UUID playerUUID) {
        return (int) (getDiscount(playerUUID) * 100);
    }

        public int getTradeCount(UUID playerUUID) {
        return playerTradeCounts.getOrDefault(playerUUID, 0);
    }

        public long getLastInteraction(UUID playerUUID) {
        return lastInteraction.getOrDefault(playerUUID, 0L);
    }

        public boolean isFirstMeeting(UUID playerUUID) {
        return !playerTradeCounts.containsKey(playerUUID);
    }

        public UUID getVillagerUUID() {
        return villagerUUID;
    }

        public void setVillagerUUID(UUID villagerUUID) {
        this.villagerUUID = villagerUUID;
    }

        public String getCustomName() {
        return customName;
    }

        public void setCustomName(String customName) {
        this.customName = customName;
    }

        public Map<UUID, Integer> getPlayerTradeCounts() {
        return playerTradeCounts;
    }

        public void setPlayerTradeCounts(Map<UUID, Integer> playerTradeCounts) {
        this.playerTradeCounts = playerTradeCounts;
    }

        public Map<UUID, Long> getLastInteraction() {
        return lastInteraction;
    }

        public void setLastInteraction(Map<UUID, Long> lastInteraction) {
        this.lastInteraction = lastInteraction;
    }

        public Map<UUID, Double> getDiscountMap() {
        return discountMap;
    }

        public void setDiscountMap(Map<UUID, Double> discountMap) {
        this.discountMap = discountMap;
    }

        @Override
    public String toString() {
        return "VillagerData{" +
                "villagerUUID=" + villagerUUID +
                ", customName='" + customName + '\'' +
                ", playerTradeCounts=" + playerTradeCounts +
                ", lastInteraction=" + lastInteraction +
                ", discountMap=" + discountMap +
                '}';
    }

}
