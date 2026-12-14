package org.enthusia.tags;

import org.bukkit.configuration.file.YamlConfiguration;

/** Add only this dated card. Never repair or overwrite a conflicting administrator entry. */
final class FirstLightRewardMigration {
    private static final String PATH = "rewards.first_light_2027";

    private FirstLightRewardMigration() {}

    static boolean addIfMissing(YamlConfiguration config, YamlConfiguration defaults, ConfigMigrator.MigrationReport report) {
        if (config.contains(PATH) || !defaults.isConfigurationSection(PATH)) return false;
        config.set(PATH, defaults.get(PATH));
        report.added("rewards.yml: added First Light 2027");
        return true;
    }
}
