package org.enthusia.tags.rewards;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/** Add new, independently claimable cards without touching existing definitions or receipts. */
public final class CosmeticMilestoneMigration {
    static final String PREFIX = "cosmetic_milestone_";
    private static final String CATEGORY = "cosmetic_milestones";
    private static final String NODE_PREFIX = "enthusia.cosmetics.";

    private CosmeticMilestoneMigration() { }

    public static boolean isMilestone(String id) {
        return id.toLowerCase(Locale.ROOT).startsWith(PREFIX);
    }

    public static int addMissing(ConfigurationSection target, ConfigurationSection defaults) {
        var bundled = defaults.getConfigurationSection("rewards");
        if (bundled == null) return 0;
        var existing = target.getConfigurationSection("rewards");
        if (existing == null) {
            if (target.contains("rewards")) return 0;
            existing = target.createSection("rewards");
        }

        Set<String> assigned = existingGrants(existing);
        Set<String> existingIds = new HashSet<>();
        for (String id : existing.getKeys(false)) {
            existingIds.add(id.toLowerCase(Locale.ROOT));
        }
        int added = 0;
        for (String id : bundled.getKeys(false)) {
            if (!isMilestone(id) || !existingIds.add(id.toLowerCase(Locale.ROOT))) continue;
            if (copyCard(existing, id, bundled.getConfigurationSection(id), assigned)) added++;
        }
        return added;
    }

    // Reserve administrator-owned grants even when their card is hidden or currently unavailable.
    // An unavailable claim is not permission to introduce a second path to the same entitlement.
    private static Set<String> existingGrants(ConfigurationSection existing) {
        Set<String> assigned = new HashSet<>();
        for (String id : existing.getKeys(false)) {
            var actions = existing.getConfigurationSection(id + ".rewards");
            if (actions == null) continue;
            for (String key : actions.getKeys(false)) {
                String node = literalCosmeticGrant(actions.getConfigurationSection(key));
                if (node != null) assigned.add(node);
            }
        }
        return assigned;
    }

    private static boolean copyCard(ConfigurationSection existing, String id,
                                    ConfigurationSection template, Set<String> assigned) {
        if (template == null || !CATEGORY.equals(template.getString("category"))) return false;
        var eligible = unassignedActions(template.getConfigurationSection("rewards"), assigned);
        if (eligible.isEmpty()) return false;
        var card = existing.createSection(id);
        for (String key : template.getKeys(false)) {
            if ("rewards".equals(key)) continue;
            var section = template.getConfigurationSection(key);
            if (section == null) card.set(key, template.get(key));
            else copySection(section, card.createSection(key));
        }
        card.createSection("rewards", eligible);
        return true;
    }

    private static Map<String, Object> unassignedActions(ConfigurationSection actions, Set<String> assigned) {
        if (actions == null) return Map.of();
        var eligible = new LinkedHashMap<String, Object>();
        for (String key : actions.getKeys(false)) {
            var action = actions.getConfigurationSection(key);
            String node = literalCosmeticGrant(action);
            if (node != null && node.equals(NODE_PREFIX + key) && assigned.add(node)) {
                eligible.put(key, action.getValues(false));
            }
        }
        return eligible;
    }

    private static String literalCosmeticGrant(ConfigurationSection action) {
        if (action == null || !"COMMAND".equalsIgnoreCase(action.getString("type"))) return null;
        String template = action.getString("id");
        if (template == null) return null;
        String node = RewardCommandDelivery.findLiteralGrant(template);
        return node != null && node.startsWith(NODE_PREFIX) ? node : null;
    }

    private static void copySection(ConfigurationSection source, ConfigurationSection target) {
        for (String key : source.getKeys(false)) {
            var child = source.getConfigurationSection(key);
            if (child == null) target.set(key, source.get(key));
            else copySection(child, target.createSection(key));
        }
    }
}