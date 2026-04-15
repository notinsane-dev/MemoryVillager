package dev.insane.memoryvillager.util;

import dev.insane.memoryvillager.MemoryVillager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CompatibilityUtil {

    // Prevents discount compounding: stores the original pre-discount price per villager recipe.
    private static final Map<String, Integer> BASE_PRICE_CACHE = new ConcurrentHashMap<>();
    // Tracks last plugin-applied discounted price to detect natural price changes (restock/demand).
    private static final Map<String, Integer> LAST_APPLIED_PRICE_CACHE = new ConcurrentHashMap<>();
    private static volatile long lastWarningAt = 0L;

    private CompatibilityUtil() {
    }

        public static int getMinorVersion() {
        int[] version = MemoryVillager.SERVER_VERSION;
        return version.length >= 3 ? version[2] : 0;
    }

        public static boolean isAtLeast(int major, int minor) {
        int[] version = MemoryVillager.SERVER_VERSION;
        int currentMajor = version.length >= 1 ? version[0] : 0;
        int currentMinor = version.length >= 2 ? version[1] : 0;

        if (currentMajor > major) {
            return true;
        }
        if (currentMajor < major) {
            return false;
        }
        return currentMinor >= minor;
    }

        public static void sendActionBar(Player player, String message) {
        if (player == null || message == null) {
            return;
        }

        try {
            player.sendActionBar(Component.text(message));
        } catch (Throwable modernError) {
            try {
                player.sendMessage(message);
            } catch (Throwable fallbackError) {
                Bukkit.getLogger().warning("MemoryVillager failed to send action bar message: " + fallbackError.getMessage());
            }
        }
    }

        public static boolean applyDiscount(Villager villager, int index, double discount) {
        try {
            int[] preview = getDiscountPricePreview(villager, index, discount);
            if (preview == null) {
                return false;
            }

            List<MerchantRecipe> recipes = villager.getRecipes();
            MerchantRecipe originalRecipe = recipes.get(index);
            List<ItemStack> originalIngredients = originalRecipe.getIngredients();
            ItemStack firstIngredient = originalIngredients.get(0);
            int discountedAmount = preview[1];

            MerchantRecipe discountedRecipe = new MerchantRecipe(
                    originalRecipe.getResult(),
                    originalRecipe.getUses(),
                    originalRecipe.getMaxUses(),
                    true
            );

                discountedRecipe.setVillagerExperience(originalRecipe.getVillagerExperience());
                discountedRecipe.setPriceMultiplier(originalRecipe.getPriceMultiplier());
                discountedRecipe.setDemand(originalRecipe.getDemand());
                discountedRecipe.setSpecialPrice(originalRecipe.getSpecialPrice());

            ItemStack discountedFirstIngredient = firstIngredient.clone();
            discountedFirstIngredient.setAmount(discountedAmount);
            discountedRecipe.addIngredient(discountedFirstIngredient);

            if (originalIngredients.size() > 1) {
                ItemStack secondIngredient = originalIngredients.get(1);
                if (secondIngredient != null && secondIngredient.getType() != Material.AIR) {
                    discountedRecipe.addIngredient(secondIngredient.clone());
                }
            }

            List<MerchantRecipe> updatedRecipes = new ArrayList<>(recipes);
            updatedRecipes.set(index, discountedRecipe);
            villager.setRecipes(updatedRecipes);

            String priceKey = villager.getUniqueId() + ":" + index;
            LAST_APPLIED_PRICE_CACHE.put(priceKey, discountedAmount);
            return true;
        } catch (Exception e) {
            logWarningRateLimited("Discount failed: " + e.getClass().getName() + ": " + e.getMessage());
            return false;
        }
    }

    private static void logWarningRateLimited(String message) {
        long now = System.currentTimeMillis();
        if (now - lastWarningAt < 10000L) {
            return;
        }
        lastWarningAt = now;
        Bukkit.getLogger().warning(message);
    }

        public static int[] getDiscountPricePreview(Villager villager, int index, double discount) {
        if (villager == null) {
            return null;
        }

        List<MerchantRecipe> recipes = villager.getRecipes();
        if (recipes == null || recipes.isEmpty()) {
            return null;
        }

        if (index < 0 || index >= recipes.size()) {
            return null;
        }

        MerchantRecipe recipe = recipes.get(index);
        if (recipe == null) {
            return null;
        }

        List<ItemStack> ingredients = recipe.getIngredients();
        if (ingredients == null || ingredients.isEmpty()) {
            return null;
        }

        ItemStack firstIngredient = ingredients.get(0);
        if (firstIngredient == null || firstIngredient.getType() == Material.AIR) {
            return null;
        }

        double normalizedDiscount = Math.max(0.0, Math.min(discount, 0.95));

        int currentAmount = firstIngredient.getAmount();
        String priceKey = villager.getUniqueId() + ":" + index;
        Integer cachedBase = BASE_PRICE_CACHE.get(priceKey);
        Integer lastAppliedAmount = LAST_APPLIED_PRICE_CACHE.get(priceKey);

        int baseAmount;
        if (cachedBase == null) {
            baseAmount = currentAmount;
        } else if (lastAppliedAmount != null && currentAmount == lastAppliedAmount) {
            baseAmount = cachedBase;
        } else {
            baseAmount = currentAmount;
        }

        BASE_PRICE_CACHE.put(priceKey, baseAmount);

        int discountedAmount = Math.max(1, (int) Math.round(baseAmount * (1.0 - normalizedDiscount)));
        return new int[]{baseAmount, discountedAmount};
    }
}
