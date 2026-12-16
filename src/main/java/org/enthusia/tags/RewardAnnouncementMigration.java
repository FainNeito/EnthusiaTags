package org.enthusia.tags;

import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/** One-time v9 policy update for the eight existing voting-related reward IDs only. */
final class RewardAnnouncementMigration {
    private static final List<String> PUBLIC_ON_COMPLETION = List.of(
        "namemc_trailmark", "vote_1", "vote_25", "vote_50", "vote_100", "vote_250", "vote_500", "vote_1000");

    private RewardAnnouncementMigration() {}

    static boolean migrate(ConfigurationSection config, ConfigMigrator.MigrationReport report) {
        boolean changed = false;
        for (String id : PUBLIC_ON_COMPLETION) {
            String path = "rewards." + id + ".announce-completion";
            // Missing keys already announce. Do not recreate a removed reward or touch any custom fields or IDs.
            if (Boolean.FALSE.equals(config.get(path))) {
                config.set(path, true);
                report.migrated("rewards.yml: enabled earned advancement announcement for " + id);
                changed = true;
            }
        }
        return changed;
    }
}
