package dev.insane.memoryvillager.commands;

import dev.insane.memoryvillager.MemoryVillager;
import dev.insane.memoryvillager.managers.DialogueManager;
import dev.insane.memoryvillager.managers.MemoryManager;
import dev.insane.memoryvillager.models.VillagerData;
import dev.insane.memoryvillager.util.VillagerIdentity;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class VillagerCommand implements CommandExecutor, TabCompleter {

    private final MemoryManager memoryManager;
    private final JavaPlugin plugin;

        public VillagerCommand(MemoryManager memoryManager, JavaPlugin plugin) {
        this.memoryManager = memoryManager;
        this.plugin = plugin;
    }

        @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            sendUsage(player);
            return true;
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);

        switch (subcommand) {
            case "info":
                handleInfo(player);
                break;
            case "name":
                handleName(player, args);
                break;
            case "reset":
                handleReset(player);
                break;
            case "reload":
                handleReload(player);
                break;
            default:
                sendUsage(player);
                break;
        }

        return true;
    }

        private void handleInfo(Player player) {
        if (!player.hasPermission("memoryvillager.use")) {
            player.sendMessage("§cYou don't have permission to use this command.");
            return;
        }

        Villager villager = getLookedAtVillager(player);
        if (villager == null) {
            player.sendMessage("§cLook at a villager to use this command.");
            return;
        }

        String villagerId = VillagerIdentity.getOrCreateId(villager);
        if (villagerId == null) {
            player.sendMessage("§cCould not identify this villager.");
            return;
        }

        UUID villagerUUID = UUID.fromString(villagerId);
        VillagerData data = memoryManager.getVillagerData(villagerUUID);
        if (data == null) {
            player.sendMessage("§cCould not load villager memory.");
            return;
        }

        UUID playerUUID = player.getUniqueId();
        String customName = data.getCustomName() != null ? data.getCustomName() : "Unnamed";
        int tradeCount = data.getTradeCount(playerUUID);
        int discountPercent = data.getDiscountPercent(playerUUID);
        String lastInteraction = getTimeAgo(data.getLastInteraction(playerUUID));
        int uniquePlayers = data.getPlayerTradeCounts() != null ? data.getPlayerTradeCounts().size() : 0;

        player.sendMessage("§6§l--- Villager Memory ---");
        player.sendMessage("§eName: §f" + customName);
        player.sendMessage("§eTrades with you: §f" + tradeCount);
        player.sendMessage("§eLoyalty Discount: §f" + discountPercent + "%");
        player.sendMessage("§eLast Interaction: §f" + lastInteraction);
        player.sendMessage("§eTotal unique players: §f" + uniquePlayers);
        player.sendMessage("§6§l-----------------------");
    }

        private void handleName(Player player, String[] args) {
        if (!player.hasPermission("memoryvillager.use")) {
            player.sendMessage("§cYou don't have permission to use this command.");
            return;
        }

        if (args.length < 2) {
            player.sendMessage("§cUsage: /villager name <name>");
            return;
        }

        Villager villager = getLookedAtVillager(player);
        if (villager == null) {
            player.sendMessage("§cLook at a villager to use this command.");
            return;
        }

        String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        if (name.isEmpty()) {
            player.sendMessage("§cUsage: /villager name <name>");
            return;
        }

        if (name.length() > 24 || !name.matches("[A-Za-z0-9\\- ]+")) {
            player.sendMessage("§cName must be 24 characters or fewer and contain only letters, numbers, spaces, or hyphens.");
            return;
        }

        String villagerId = VillagerIdentity.getOrCreateId(villager);
        if (villagerId == null) {
            player.sendMessage("§cCould not identify this villager.");
            return;
        }

        UUID villagerUUID = UUID.fromString(villagerId);
        memoryManager.nameVillager(villagerUUID, name);
        villager.customName(Component.text(name));
        villager.setCustomNameVisible(true);
        player.sendMessage("§aVillager named '§f" + name + "§a' successfully!");
    }

        private void handleReset(Player player) {
        if (!player.hasPermission("memoryvillager.admin")) {
            player.sendMessage("§cYou don't have permission to reset villager memory.");
            return;
        }

        Villager villager = getLookedAtVillager(player);
        if (villager == null) {
            player.sendMessage("§cLook at a villager to use this command.");
            return;
        }

        String villagerId = VillagerIdentity.getOrCreateId(villager);
        if (villagerId == null) {
            player.sendMessage("§cCould not identify this villager.");
            return;
        }

        UUID villagerUUID = UUID.fromString(villagerId);
        memoryManager.resetVillager(villagerUUID);
        player.sendMessage("§aVillager memory has been reset successfully.");
        plugin.getLogger().info(player.getName() + " reset memory for villager " + villagerUUID);
    }

        private void handleReload(Player player) {
        if (!player.hasPermission("memoryvillager.admin")) {
            player.sendMessage("§cYou don't have permission to reload dialogues.");
            return;
        }

        if (!(plugin instanceof MemoryVillager)) {
            player.sendMessage("§cUnable to reload dialogues right now.");
            return;
        }

        MemoryVillager mainPlugin = (MemoryVillager) plugin;
        DialogueManager dialogueManager = mainPlugin.getDialogueManager();
        if (dialogueManager == null) {
            player.sendMessage("§cDialogue manager is not available.");
            return;
        }

        dialogueManager.reloadDialogues();
        player.sendMessage("§aDialogues reloaded successfully.");
    }

        private void sendUsage(Player player) {
        player.sendMessage("§6§lMemoryVillager Commands:");
        player.sendMessage("§e/villager info §7— View memory stats of looked-at villager");
        player.sendMessage("§e/villager name <name> §7— Name the villager you are looking at");
        player.sendMessage("§e/villager reset §7— Reset memory of looked-at villager (Admin)");
        player.sendMessage("§e/villager reload §7— Reload dialogues.yml (Admin)");
    }

        private Villager getLookedAtVillager(Player player) {
        Entity target = player.getTargetEntity(5);
        if (target instanceof Villager) {
            Villager villager = (Villager) target;
            if (VillagerIdentity.isManagedVillager(villager)) {
                return villager;
            }
        }
        return null;
    }

        private String getTimeAgo(long timestamp) {
        if (timestamp == 0L) {
            return "never";
        }

        long diff = System.currentTimeMillis() - timestamp;

        if (diff < 60000L) {
            return "just now";
        }
        if (diff < 3600000L) {
            long minutes = diff / 60000L;
            return minutes + " minute" + (minutes == 1 ? "" : "s") + " ago";
        }
        if (diff < 86400000L) {
            long hours = diff / 3600000L;
            return hours + " hour" + (hours == 1 ? "" : "s") + " ago";
        }

        long days = diff / 86400000L;
        return days + " day" + (days == 1 ? "" : "s") + " ago";
    }

        @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            String input = args[0].toLowerCase(Locale.ROOT);

            List<String> options = new ArrayList<>(Arrays.asList("info", "name", "reset", "reload"));
            if (!(sender instanceof Player) || !sender.hasPermission("memoryvillager.admin")) {
                options.remove("reset");
                options.remove("reload");
            }

            for (String option : options) {
                if (option.startsWith(input)) {
                    completions.add(option);
                }
            }
            return completions;
        }

        if (args.length == 2 && "name".equalsIgnoreCase(args[0])) {
            return Collections.emptyList();
        }

        return Collections.emptyList();
    }
}
