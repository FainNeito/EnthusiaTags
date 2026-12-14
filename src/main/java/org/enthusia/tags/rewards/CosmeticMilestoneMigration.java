package org.enthusia.tags.rewards;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/** Add new, independently claimable cards without touching existing definitions or receipts. */
public final class CosmeticMilestoneMigration {
    static final String PREFIX = "cosmetic_milestone_";
    private static final String CATEGORY = "cosmetic_milestones";
    private static final String NODE_PREFIX = "enthusia.cosmetics.";

    private CosmeticMilestoneMigration() { }

    public static int addMissing(ConfigurationSection target, ConfigurationSection defaults) {
        var bundled = defaults.getConfigurationSection("rewards");
        if (bundled == null) return 0;
        var existing = target.getConfigurationSection("rewards");
        if (existing == null) {
            if (target.contains("rewards")) return 0;
            existing = target.createSection("rewards");
        }

        Set<String> assigned = new HashSet<>();
        Set<String> existingIds = new HashSet<>();
        for (String id : existing.getKeys(false)) {
            existingIds.add(id.toLowerCase(Locale.ROOT));
            var actions = existing.getConfigurationSection(id + ".rewards");
            if (actions != null) {
                for (String key : actions.getKeys(false)) {
                    String node = literalCosmeticGrant(actions.getConfigurationSection(key));
                    if (node != null) assigned.add(node);
                }
            }
        }

        int added = 0;
        for (String id : bundled.getKeys(false)) {
            if (!id.startsWith(PREFIX) || existingIds.contains(id.toLowerCase(Locale.ROOT))) continue;
            var template = bundled.getConfigurationSection(id);
            if (template == null || !CATEGORY.equals(template.getString("category"))) continue;
            var actions = template.getConfigurationSection("rewards");
            if (actions == null) continue;
            var eligible = new java.util.LinkedHashMap<String, Object>();
            for (String key : actions.getKeys(false)) {
                var action = actions.getConfigurationSection(key);
                String node = literalCosmeticGrant(action);
                if (node != null && node.equals(NODE_PREFIX + key) && assigned.add(node)) {
                    eligible.put(key, action.getValues(false));
                }
            }
            if (eligible.isEmpty()) continue;
            var card = existing.createSection(id);
            for (String key : template.getKeys(false)) {
                if ("rewards".equals(key)) continue;
                var section = template.getConfigurationSection(key);
                if (section == null) card.set(key, template.get(key));
                else copySection(section, card.createSection(key));
            }
            card.createSection("rewards", eligible);
            added++;
        }
        return added;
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