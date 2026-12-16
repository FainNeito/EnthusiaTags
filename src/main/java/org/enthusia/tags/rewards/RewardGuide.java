package org.enthusia.tags.rewards;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.enthusia.tags.RetentionPalette;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.enthusia.tags.advancements.domain.GoldEligibility;

/** Voluntary chat navigation only. Existing menus remain authoritative for claims. */
final class RewardGuide {
    private static final String PERMISSION = "enthusia.tags.rewards";
    private static final String CONFIG = "rewards.guide.";
    static final List<String> PATHS = List.of("build", "social", "combat");
    private static final int MAX_PENDING = 128;
    private final JavaPlugin plugin;
    private final RewardService service;
    private final RewardMenuItems presentation;
    private final java.util.Set<UUID> pending = ConcurrentHashMap.newKeySet();

    RewardGuide(JavaPlugin plugin, RewardService service, RewardMenuItems presentation) {
        this.plugin = plugin;
        this.service = service;
        this.presentation = presentation;
    }

    boolean allowed(Player player) {
        return player.isOnline() && player.hasPermission(PERMISSION) && service.isAvailable()
            && plugin.getConfig().getBoolean(CONFIG + "enabled", false);
    }

    void showUsage(Player player) {
        if (!allowed(player)) {
            player.sendMessage(browseHint("", "rewards."));
            return;
        }
        player.sendMessage(Component.text("Use ", RetentionPalette.CREAM)
            .append(Component.text("/rewards guide", RetentionPalette.GOLD))
            .append(Component.text(" build, social or combat.")));
    }

    private static Component browseHint(String notice, String destination) {
        return Component.text(notice, RetentionPalette.WARNING)
            .append(Component.text("Use ", RetentionPalette.CREAM))
            .append(Component.text("/rewards", RetentionPalette.GOLD))
            .append(Component.text(" to browse " + destination, RetentionPalette.CREAM));
    }

    private static Component link(String label, String command) {
        return Component.text("[", RetentionPalette.CRIMSON)
            .append(Component.text(label, RetentionPalette.GOLD))
            .append(Component.text("]"))
            .clickEvent(ClickEvent.runCommand(command));
    }

    void open(Player player, String path) {
        if (!allowed(player)) {
            player.sendMessage(browseHint("The reward guide is unavailable. ", "rewards."));
            return;
        }
        if (path == null) {
            showPaths(player);
            return;
        }
        String selected = path.toLowerCase(Locale.ROOT);
        if (!PATHS.contains(selected)) {
            showUsage(player);
            return;
        }
        UUID playerId = player.getUniqueId();
        if (pending.size() >= MAX_PENDING || pending.contains(playerId)) return;
        RewardDefinition target = findGoal(player, selected);
        if (target == null) {
            player.sendMessage(browseHint("No new goal is available for this path right now. ", "your progress."));
            return;
        }
        if (!pending.add(playerId)) return;
        try {
            preview(player, playerId, target);
        } catch (RuntimeException unavailable) {
            releaseFailedPreview(playerId, unavailable);
        }
    }

    private void releaseFailedPreview(UUID playerId, RuntimeException failure) {
        pending.remove(playerId);
        if (plugin.isEnabled()) {
            plugin.getLogger().warning("Could not schedule a reward guide preview ("
                + failure.getClass().getSimpleName() + "). The player can retry.");
        }
    }

    private RewardDefinition findGoal(Player player, String path) {
        return plugin.getConfig().getStringList(CONFIG + "paths." + path).stream().limit(16)
            .map(id -> service.getRewards().get(id.trim().toLowerCase(Locale.ROOT)))
            .filter(java.util.Objects::nonNull).filter(goal -> service.isGuideGoalReady(player, goal))
            .findFirst().orElse(null);
    }

    private void showPaths(Player player) {
        player.sendMessage(Component.text("Enthusia", RetentionPalette.GOLD)
            .append(Component.text(" | ", RetentionPalette.CRIMSON))
            .append(Component.text("Choose your next goal", RetentionPalette.CREAM)));
        for (String choice : PATHS) {
            String name = switch (choice) {
                case "build" -> "Build and earn";
                case "social" -> "Social and explore";
                default -> "Fight and compete";
            };
            player.sendMessage(findGoal(player, choice) == null
                ? Component.text(name + ": no new goal available right now", RetentionPalette.COPPER)
                : link(name, "/rewards guide " + choice));
        }
    }

    private void preview(Player player, UUID playerId, RewardDefinition target) {
        long generation = service.getGuideGeneration();
        player.sendMessage(Component.text("Checking your goal...", RetentionPalette.PALE_GOLD));
        service.previewGuideGold(player, target).whenComplete((gold, failure) -> {
            try {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    pending.remove(playerId);
                    Player current = plugin.getServer().getPlayer(playerId);
                    if (!canRender(current, player, generation, target) || failure != null) return;
                    render(current, target, gold == null ? GoldEligibility.UNKNOWN : gold);
                });
            } catch (RuntimeException unavailable) {
                releaseFailedPreview(playerId, unavailable);
            }
        });
    }

    boolean canRender(Player current, Player original, long generation, RewardDefinition target) {
        return current != null && current == original && allowed(current) && generation == service.getGuideGeneration()
            && service.getRewards().get(target.getId().toLowerCase(Locale.ROOT)) == target && service.isGuideGoalReady(current, target);
    }

    private void render(Player player, RewardDefinition goal, GoldEligibility gold) {
        var legacy = LegacyComponentSerializer.legacyAmpersand();
        player.sendMessage(legacy.deserialize(goal.getName()).colorIfAbsent(RetentionPalette.GOLD));
        goal.getDescription().forEach(line -> player.sendMessage(legacy.deserialize(line).colorIfAbsent(RetentionPalette.CREAM)));
        for (RewardCriterion criterion : goal.getCriteria()) {
            String label = goal.getCriteria().size() == 1 ? "Progress" : RewardMenuText.criterionLabel(criterion);
            player.sendMessage(Component.text(label + ": ", RetentionPalette.CREAM)
                .append(Component.text(service.formatProgress(player, criterion), RetentionPalette.PALE_GOLD)));
        }
        renderActions(player, goal, gold);
        player.sendMessage(link("Open goal", "/rewards open " + goal.getId()));
    }

    private void renderActions(Player player, RewardDefinition goal, GoldEligibility gold) {
        for (RewardAction action : goal.getActions()) {
            if (!action.isGoldNetworkLimited() || gold == GoldEligibility.ALLOWED) {
                player.sendMessage(Component.text(presentation.action(action, goal), RetentionPalette.AMBER));
            }
        }
        if (goal.getActions().stream().anyMatch(RewardAction::isGoldNetworkLimited)) {
            String text = switch (gold) {
                case ALLOWED -> "Gold eligibility is checked again when you claim. Completing a goal does not pay automatically.";
                case BLOCKED -> "Gold is unavailable for this goal on this account. Other rewards may still be available.";
                case UNKNOWN -> "Gold eligibility is unavailable right now. Check the reward screen for details.";
            };
            player.sendMessage(Component.text(text, gold == GoldEligibility.ALLOWED
                ? RetentionPalette.CREAM : RetentionPalette.WARNING));
        }
    }
}
