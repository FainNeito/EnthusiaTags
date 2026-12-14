package org.enthusia.tags;

import org.bukkit.configuration.file.YamlConfiguration;

/** Add only this dated card. Never repair or overwrite a conflicting administrator entry. */
final class FirstLightRewardMigration {
    private static final String ID = "first_light_2027";
    private static final String PATH = "rewards." + ID;

    private FirstLightRewardMigration() {}

    static boolean addIfMissing(YamlConfiguration config, YamlConfiguration defaults, ConfigMigrator.MigrationReport report) {
        if (!defaults.isConfigurationSection(PATH)) return false;
        var rewards = config.getConfigurationSection("rewards");
        if (rewards == null && config.contains("rewards")) return false;
        if (rewards != null && rewards.getKeys(false).stream().anyMatch(ID::equalsIgnoreCase)) return false;
        config.set(PATH, defaults.get(PATH));
        report.added("rewards.yml: added First Light 2027");
        return true;
    }
}
