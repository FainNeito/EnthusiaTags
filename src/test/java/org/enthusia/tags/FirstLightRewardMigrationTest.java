package org.enthusia.tags;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import static org.junit.jupiter.api.Assertions.*;

class FirstLightRewardMigrationTest {
    @Test void addsMissingRewardButPreservesExistingAdministratorEntry() {
        var defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(
            Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream("rewards.yml")), StandardCharsets.UTF_8));
        assertFalse(defaults.getStringList("rewards.first_light_2027.description").stream()
            .anyMatch(line -> line.contains("Daybreak") || line.contains("Afterglow")));
        var config = new YamlConfiguration();
        var report = new ConfigMigrator.MigrationReport();
        assertTrue(FirstLightRewardMigration.addIfMissing(config, defaults, report));
        assertEquals("holidays:first_light_2027", config.getString("rewards.first_light_2027.criteria.show.key"));
        config.set("rewards.first_light_2027.name", "custom");
        assertFalse(FirstLightRewardMigration.addIfMissing(config, defaults, report));
        assertEquals("custom", config.getString("rewards.first_light_2027.name"));
    }

    @Test void caseVariantReservesTheRewardIdWithoutModifyingItsContents() {
        var defaults = new YamlConfiguration();
        defaults.set("rewards.first_light_2027.name", "Bundled");
        var config = new YamlConfiguration();
        config.set("rewards.FIRST_Light_2027.name", "Custom");
        String before = config.saveToString();
        assertFalse(FirstLightRewardMigration.addIfMissing(config, defaults, new ConfigMigrator.MigrationReport()));
        assertEquals(before, config.saveToString());
        assertFalse(config.contains("rewards.first_light_2027"));
    }

    @Test void legacyAndDatedMigrationTogetherCannotAddAShadowCard() {
        var defaults = new YamlConfiguration();
        defaults.set("rewards.first_light_2027.name", "Bundled");
        var config = new YamlConfiguration();
        config.set("rewards.FIRST_LIGHT_2027.name", "Custom");
        var report = new ConfigMigrator.MigrationReport();
        RewardConfigV5Migration.migrateRewards(config, defaults, report);
        assertFalse(FirstLightRewardMigration.addIfMissing(config, defaults, report));
        assertEquals("Custom", config.getString("rewards.FIRST_LIGHT_2027.name"));
        assertFalse(config.contains("rewards.first_light_2027"));
    }

    @Test void nonSectionRewardsAreNotReplaced() {
        var defaults = new YamlConfiguration();
        defaults.set("rewards.first_light_2027.name", "Bundled");
        var config = new YamlConfiguration();
        config.set("rewards", "keep");
        assertFalse(FirstLightRewardMigration.addIfMissing(config, defaults, new ConfigMigrator.MigrationReport()));
        assertEquals("keep", config.getString("rewards"));
    }
}
