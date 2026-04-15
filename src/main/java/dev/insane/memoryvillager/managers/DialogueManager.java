package dev.insane.memoryvillager.managers;

import dev.insane.memoryvillager.models.VillagerData;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.*;

public class DialogueManager {

    private final JavaPlugin plugin;
    private FileConfiguration dialogueConfig;
    private final Map<String, List<String>> dialogueCache;
    private final Random random;

        public DialogueManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dialogueCache = new HashMap<>();
        this.random = new Random();
        loadDialogues();
    }

        public void loadDialogues() {
        dialogueCache.clear();

        File dialogueFile = new File(plugin.getDataFolder(), "dialogues.yml");

        if (!dialogueFile.exists()) {
            plugin.saveResource("dialogues.yml", false);
        }

        dialogueConfig = YamlConfiguration.loadConfiguration(dialogueFile);

        String[] categories = {"first_meeting", "returning", "regular", "loyal"};
        int totalLines = 0;

        for (String category : categories) {
            List<String> lines = dialogueConfig.getStringList(category);
            dialogueCache.put(category, lines);
            totalLines += lines.size();
        }

        plugin.getLogger().info("Loaded " + totalLines + " dialogue lines");
    }

        public String getDialogue(VillagerData data, UUID playerUUID) {
        String category;
        if (data.isFirstMeeting(playerUUID)) {
            category = "first_meeting";
        } else {
            int tradeCount = data.getTradeCount(playerUUID);
            if (tradeCount < 10) {
                category = "returning";
            } else if (tradeCount < 50) {
                category = "regular";
            } else {
                category = "loyal";
            }
        }

        List<String> dialogues = dialogueCache.get(category);
        if (dialogues == null || dialogues.isEmpty()) {
            return "Hmm...";
        }

        String dialogue = dialogues.get(random.nextInt(dialogues.size()));

        dialogue = replacePlaceholders(dialogue, data, playerUUID);

        return dialogue;
    }

        private String replacePlaceholders(String dialogue, VillagerData data, UUID playerUUID) {
        Player player = Bukkit.getPlayer(playerUUID);
        String playerName = player != null ? player.getName() : Bukkit.getOfflinePlayer(playerUUID).getName();
        if (playerName != null) {
            dialogue = dialogue.replace("{player}", playerName);
        }

        dialogue = dialogue.replace("{trades}", String.valueOf(data.getTradeCount(playerUUID)));

        dialogue = dialogue.replace("{discount}", String.valueOf(data.getDiscountPercent(playerUUID)));

        String villagerName = data.getCustomName() != null ? data.getCustomName() : "the villager";
        dialogue = dialogue.replace("{villager_name}", villagerName);

        return dialogue;
    }

        public void reloadDialogues() {
        loadDialogues();
        plugin.getLogger().info("Dialogues reloaded");
    }

        public int getCategorySize(String category) {
        List<String> lines = dialogueCache.get(category);
        return lines != null ? lines.size() : 0;
    }

}
