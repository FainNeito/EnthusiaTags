package org.enthusia.tags.rewards;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.enthusia.tags.EnthusiaTagsPlugin;
import org.enthusia.tags.Messages;
import org.enthusia.tags.TagService;

import java.util.Collections;
import java.util.List;

public final class RewardsCommand implements CommandExecutor, TabCompleter {
    private static final String KOTH = "koth";
    private static final String GUIDE = "guide";
    private final RewardGuide guide;
    private final RewardMenu rewardMenu;
    private final Messages messages;
    private final EnthusiaTagsPlugin plugin;
    private final RewardService rewardService;

    public RewardsCommand(RewardService rewardService, TagService tagService, Messages messages, EnthusiaTagsPlugin plugin) {
        this.rewardMenu = new RewardMenu(rewardService, tagService);
        this.rewardService = rewardService;
        this.messages = messages;
        this.plugin = plugin;
        this.guide = new RewardGuide(plugin, rewardService, new RewardMenuItems(rewardService, tagService));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase(KOTH)) {
            if (!(sender instanceof Player player)) { sender.sendMessage(message("players-only")); return true; }
            String page = args.length > 1 ? args[1].toLowerCase(java.util.Locale.ROOT) : "home";
            if (args.length > 2 || !KothRewardsHook.validPage(page)) {
                player.sendMessage(Component.text("/rewards koth [challenges|claims|results]")); return true;
            }
            rewardMenu.openKoth(player, page);
            return true;
        }
        if (!rewardService.isAvailable()) {
            sender.sendMessage(message("rewards-service-unavailable"));
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("enthusia.tags.admin")) {
                sender.sendMessage(message("no-permission"));
                return true;
            }
            plugin.reloadAllFiles();
            sender.sendMessage(message("config-reloaded"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(message("players-only"));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase(GUIDE)) {
            if (args.length > 2) guide.showUsage(player);
            else guide.open(player, args.length == 2 ? args[1] : null);
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("retryitems")) {
            rewardService.retryQueuedItems(player);
            player.sendMessage(Component.text("Queued item delivery retry requested."));
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("open")) {
            RewardDefinition reward = rewardService.getRewards().get(args[1].toLowerCase(java.util.Locale.ROOT));
            if (reward == null || (reward.isHiddenUntilEarned() && !rewardService.canReveal(player, reward))) {
                player.sendMessage(Component.text("Unknown reward."));
                return true;
            }
            player.openInventory(rewardMenu.createFocused(player, reward));
            return true;
        }
        player.openInventory(rewardMenu.create(player));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            var options = new java.util.ArrayList<String>();
            if (sender.hasPermission("enthusia.tags.admin")) options.addAll(List.of("reload", "open"));
            options.addAll(List.of("retryitems", KOTH));
            if (sender instanceof Player player && guide.allowed(player)) options.add(GUIDE);
            return List.copyOf(options);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase(GUIDE) && sender instanceof Player player
                && guide.allowed(player)) return RewardGuide.PATHS;
        if (args.length == 2 && args[0].equalsIgnoreCase(KOTH)) return List.of("challenges", "claims", "results");
        return Collections.emptyList();
    }

    public RewardMenu getRewardMenu() {
        return rewardMenu;
    }

    private Component message(String key) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(messages.get(key));
    }
}
