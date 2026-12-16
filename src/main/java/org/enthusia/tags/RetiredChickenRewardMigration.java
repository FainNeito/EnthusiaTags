package org.enthusia.tags;

import java.util.Locale;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/** Removes retired catalogue definitions only; does not touch tag ownership or reward persistence. */
final class RetiredChickenRewardMigration {
    private static final Set<String> RETIRED_IDS = Set.of("died_to_chicken", "chicken_incident");

    private RetiredChickenRewardMigration() {}

    static boolean migrate(ConfigurationSection config, ConfigMigrator.MigrationReport report) {
        var rewards = config.getConfigurationSection("rewards");
        if (rewards == null) return false;
        boolean changed = false;
        for (String id : rewards.getKeys(false)) {
            if (!RETIRED_IDS.contains(id.toLowerCase(Locale.ROOT))) continue;
            rewards.set(id, null);
            report.migrated("rewards.yml: retired chicken reward entry " + id);
            changed = true;
        }
        return changed;
    }
}
