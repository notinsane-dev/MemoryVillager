package dev.insane.memoryvillager;

import dev.insane.memoryvillager.commands.VillagerCommand;
import dev.insane.memoryvillager.listeners.InteractListener;
import dev.insane.memoryvillager.listeners.ZombieVillagerCureListener;
import dev.insane.memoryvillager.listeners.TradeListener;
import dev.insane.memoryvillager.managers.DialogueManager;
import dev.insane.memoryvillager.managers.MemoryManager;
import dev.insane.memoryvillager.storage.SQLiteStorage;
import dev.insane.memoryvillager.util.CompatibilityUtil;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;

public final class MemoryVillager extends JavaPlugin {

    private static MemoryVillager instance;
    public static NamespacedKey VILLAGER_ID_KEY;
    public static int[] SERVER_VERSION = {1, 21, 1};

    private SQLiteStorage storage;
    private MemoryManager memoryManager;
    private DialogueManager dialogueManager;
    private InteractListener interactListener;

        @Override
    public void onEnable() {
        instance = this;
        VILLAGER_ID_KEY = new NamespacedKey(this, "villager_id");

        String bukkitVersion = Bukkit.getBukkitVersion();
        SERVER_VERSION = parseServerVersion(bukkitVersion);
        String runningVersion = SERVER_VERSION[0] + "." + SERVER_VERSION[1] + "." + SERVER_VERSION[2];
        if (!isAtLeastVersion(1, 21, 0)) {
            getLogger().severe("MemoryVillager requires Paper 1.21 or higher. Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getLogger().info("Running on " + runningVersion + " — all features enabled.");
        if (isAtLeastVersion(1, 26, 1)) {
            getLogger().info("Detected 1.26.1+ runtime. Compatibility mode for 1.26.x is active.");
        }

        saveDefaultConfig();
        saveResource("dialogues.yml", false);

        storage = new SQLiteStorage(getDataFolder());
        try {
            storage.init();
        } catch (SQLException e) {
            getLogger().severe("Failed to initialize database: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        memoryManager = new MemoryManager(storage, this);
        memoryManager.loadAll();
        dialogueManager = new DialogueManager(this);

        PluginManager pluginManager = getServer().getPluginManager();
        interactListener = new InteractListener(memoryManager, dialogueManager);
        pluginManager.registerEvents(interactListener, this);
        pluginManager.registerEvents(new TradeListener(memoryManager, dialogueManager), this);
        pluginManager.registerEvents(new ZombieVillagerCureListener(), this);

        VillagerCommand villagerCommand = new VillagerCommand(memoryManager, this);
        PluginCommand command = getCommand("villager");
        if (command != null) {
            command.setExecutor(villagerCommand);
            command.setTabCompleter(villagerCommand);
        } else {
            getLogger().warning("/villager command not found in plugin.yml");
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (interactListener != null) {
                interactListener.cleanupCooldowns();
            }
        }, 200L, 200L);

        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> {
            if (memoryManager != null) {
                memoryManager.saveAll();
            }
        }, getAutoSaveIntervalTicks(), getAutoSaveIntervalTicks());

        getLogger().info("=================================");
        getLogger().info("  MemoryVillager v1.0 Enabled!");
        getLogger().info("  Villagers now remember you :)");
        getLogger().info("  Compatibility mode: Paper " + CompatibilityUtil.getMinorVersion());
        getLogger().info("=================================");
    }

    private int[] parseServerVersion(String bukkitVersion) {
        int[] fallback = {1, 21, 1};
        if (bukkitVersion == null || bukkitVersion.isEmpty()) {
            return fallback;
        }

        try {
            String versionPart = bukkitVersion.split("-")[0];
            String[] pieces = versionPart.split("\\.");
            int major = pieces.length > 0 ? Integer.parseInt(pieces[0]) : 1;
            int minor = pieces.length > 1 ? Integer.parseInt(pieces[1]) : 21;
            int patch = pieces.length > 2 ? Integer.parseInt(pieces[2]) : 0;
            return new int[]{major, minor, patch};
        } catch (Exception e) {
            return fallback;
        }
    }

    private boolean isAtLeastVersion(int major, int minor, int patch) {
        int currentMajor = SERVER_VERSION.length > 0 ? SERVER_VERSION[0] : 0;
        int currentMinor = SERVER_VERSION.length > 1 ? SERVER_VERSION[1] : 0;
        int currentPatch = SERVER_VERSION.length > 2 ? SERVER_VERSION[2] : 0;

        if (currentMajor != major) {
            return currentMajor > major;
        }
        if (currentMinor != minor) {
            return currentMinor > minor;
        }
        return currentPatch >= patch;
    }

        @Override
    public void onDisable() {
        getLogger().info("Shutting down MemoryVillager...");

        Bukkit.getScheduler().cancelTasks(this);

        if (memoryManager != null) {
            memoryManager.saveAll();
        }

        try {
            if (storage != null) {
                storage.close();
            }
        } catch (Exception e) {
            getLogger().severe("Failed to close database: " + e.getMessage());
        }

        getLogger().info("=================================");
        getLogger().info("  MemoryVillager Disabled.");
        getLogger().info("  All data saved successfully.");
        getLogger().info("=================================");
    }

        public static MemoryVillager getInstance() {
        return instance;
    }

        public static boolean isDiscountEnabled() {
        return instance != null && instance.getConfig().getBoolean("discount-system.enabled", true);
    }

        public static int getMaxDiscount() {
        return instance != null ? instance.getConfig().getInt("discount-system.max-discount", 50) : 50;
    }

        public static int getTradesPerTier() {
        return instance != null ? instance.getConfig().getInt("discount-system.trades-per-tier", 10) : 10;
    }

        public static int getDiscountPerTier() {
        return instance != null ? instance.getConfig().getInt("discount-system.discount-per-tier", 5) : 5;
    }

        public static boolean isDialogueEnabled() {
        return instance != null && instance.getConfig().getBoolean("dialogue.enabled", true);
    }

        public static int getDialogueCooldownSeconds() {
        return instance != null ? instance.getConfig().getInt("dialogue.cooldown-seconds", 3) : 3;
    }

        public static boolean showDialogueInChat() {
        return instance != null && instance.getConfig().getBoolean("dialogue.show-in-chat", true);
    }

        public static boolean showDialogueActionBar() {
        return instance != null && instance.getConfig().getBoolean("dialogue.show-action-bar", true);
    }

        public static boolean isMoralSystemEnabled() {
        return instance != null && instance.getConfig().getBoolean("moral-system.enabled", true);
    }

        public static int getWarnThreshold() {
        return instance != null ? instance.getConfig().getInt("moral-system.warn-threshold", 10) : 10;
    }

        public static int getBlockThreshold() {
        return instance != null ? instance.getConfig().getInt("moral-system.block-threshold", 50) : 50;
    }

        public static long getAutoSaveIntervalTicks() {
        return instance != null ? instance.getConfig().getLong("storage.auto-save-interval", 6000L) : 6000L;
    }

        public static String getDatabaseName() {
        return instance != null ? instance.getConfig().getString("storage.database-name", "memory.db") : "memory.db";
    }

        public static String getMessagePrefix() {
        return instance != null ? instance.getConfig().getString("messages.prefix", "§6[MemoryVillager] §r") : "§6[MemoryVillager] §r";
    }

        public static String getNoPermissionMessage() {
        return instance != null ? instance.getConfig().getString("messages.no-permission", "§cYou don't have permission!") : "§cYou don't have permission!";
    }

        public static String getLookAtVillagerMessage() {
        return instance != null ? instance.getConfig().getString("messages.look-at-villager", "§cLook at a villager first!") : "§cLook at a villager first!";
    }

        public static String getVillagerNamedMessage() {
        return instance != null ? instance.getConfig().getString("messages.villager-named", "§aVillager named successfully!") : "§aVillager named successfully!";
    }

        public static String getMemoryResetMessage() {
        return instance != null ? instance.getConfig().getString("messages.memory-reset", "§aVillager memory reset!") : "§aVillager memory reset!";
    }

        public MemoryManager getMemoryManager() {
        return memoryManager;
    }

        public DialogueManager getDialogueManager() {
        return dialogueManager;
    }

        public SQLiteStorage getStorage() {
        return storage;
    }
}
