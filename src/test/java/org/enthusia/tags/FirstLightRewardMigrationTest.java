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
        var config = new YamlConfiguration();
        var report = new ConfigMigrator.MigrationReport();
        assertTrue(FirstLightRewardMigration.addIfMissing(config, defaults, report));
        assertEquals("holidays:first_light_2027", config.getString("rewards.first_light_2027.criteria.show.key"));
        config.set("rewards.first_light_2027.name", "custom");
        assertFalse(FirstLightRewardMigration.addIfMissing(config, defaults, report));
        assertEquals("custom", config.getString("rewards.first_light_2027.name"));
    }
}
