package org.enthusia.tags;
import java.nio.file.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NestedDefaultsMigrationTest {
    @TempDir Path directory;
    @Test void installsNestedCategoryDefaultsOnceAndPreservesAdminRewards() throws Exception {
        var file=directory.resolve("rewards.yml").toFile();
        var existing=new YamlConfiguration();
        existing.set("config-version",7);
        existing.set("categories.playtime.name","Custom Playtime");
        existing.set("rewards.custom.name","Keep my custom reward");
        existing.save(file);
        var plugin=mock(JavaPlugin.class);
        when(plugin.getDataFolder()).thenReturn(directory.toFile());
        when(plugin.getResource("rewards.yml")).thenAnswer(call->getClass().getResourceAsStream("/rewards.yml"));
        var migrator=new ConfigMigrator(plugin);
        migrator.migrate("rewards.yml",new ConfigMigrator.MigrationReport());
        var migrated=YamlConfiguration.loadConfiguration(file);
        assertEquals("Custom Playtime",migrated.getString("categories.playtime.name"));
        assertEquals("CLOCK",migrated.getString("categories.playtime.icon"));
        assertTrue(migrated.contains("categories.advancements"));
        assertEquals("holidays",migrated.getString("categories.halloween.parent"));
        assertFalse(migrated.contains("categories.categories"));
        assertEquals(19,migrated.getConfigurationSection("rewards").getKeys(false).size());
        assertTrue(migrated.contains("rewards.first_light_2027"));
        assertEquals("holidays",migrated.getString("categories.new_year_2027.parent"));
        assertTrue(migrated.contains("rewards.last_watch_remembered_2026"));
        String once=Files.readString(file.toPath());
        migrator.migrate("rewards.yml",new ConfigMigrator.MigrationReport());
        assertEquals(once,Files.readString(file.toPath()));
    }

    @Test void dailyDiscoveryDefaultsOffOnCurrentSchemaAndKeepsExplicitSettings() throws Exception {
        var file = directory.resolve("config.yml").toFile();
        var config = new YamlConfiguration();
        config.set("config-version", ConfigMigrator.CURRENT_CONFIG_VERSION);
        config.set("daily.timezone", "UTC");
        config.set("daily.payouts", java.util.List.of(7, 12));
        config.set("daily.ip-limit.enabled", false);
        config.save(file);
        var plugin = mock(JavaPlugin.class);
        when(plugin.getDataFolder()).thenReturn(directory.toFile());
        when(plugin.getResource("config.yml")).thenAnswer(call -> getClass().getResourceAsStream("/config.yml"));
        var migrator = new ConfigMigrator(plugin);
        migrator.migrate("config.yml", new ConfigMigrator.MigrationReport());
        var migrated = YamlConfiguration.loadConfiguration(file);
        assertTrue(migrated.isBoolean("daily.discovery.enabled"));
        assertFalse(migrated.getBoolean("daily.discovery.enabled"));
        assertEquals(120, migrated.getInt("daily.discovery.new-player-delay-seconds"));
        assertEquals(20, migrated.getInt("daily.discovery.returning-delay-seconds"));
        assertEquals("UTC", migrated.getString("daily.timezone"));
        assertEquals(java.util.List.of(7, 12), migrated.getIntegerList("daily.payouts"));
        assertFalse(migrated.getBoolean("daily.ip-limit.enabled", true));
        migrated.set("daily.discovery.enabled", true);
        migrated.set("daily.discovery.new-player-delay-seconds", 90);
        migrated.save(file);
        migrator.migrate("config.yml", new ConfigMigrator.MigrationReport());
        var again = YamlConfiguration.loadConfiguration(file);
        assertTrue(again.getBoolean("daily.discovery.enabled"));
        assertEquals(90, again.getInt("daily.discovery.new-player-delay-seconds"));
    }

    @Test void guideIsOffOnCurrentSchemaAndKeepsCustomPaths() throws Exception {
        var file = directory.resolve("config.yml").toFile();
        var config = new YamlConfiguration();
        config.set("config-version", ConfigMigrator.CURRENT_CONFIG_VERSION);
        config.set("rewards.guide.paths.social", java.util.List.of("custom_social"));
        config.save(file);
        var plugin = mock(JavaPlugin.class);
        when(plugin.getDataFolder()).thenReturn(directory.toFile());
        when(plugin.getResource("config.yml")).thenAnswer(call -> getClass().getResourceAsStream("/config.yml"));
        var migrator = new ConfigMigrator(plugin);
        migrator.migrate("config.yml", new ConfigMigrator.MigrationReport());
        var migrated = YamlConfiguration.loadConfiguration(file);
        assertTrue(migrated.isBoolean("rewards.guide.enabled"));
        assertFalse(migrated.getBoolean("rewards.guide.enabled"));
        assertEquals(java.util.List.of("custom_social"), migrated.getStringList("rewards.guide.paths.social"));
        assertTrue(migrated.getStringList("rewards.guide.paths.build").contains("starter_pack"));
        assertTrue(migrated.getStringList("rewards.guide.paths.combat").contains("first_blood"));
        migrated.set("rewards.guide.enabled", true);
        migrated.save(file);
        migrator.migrate("config.yml", new ConfigMigrator.MigrationReport());
        assertTrue(YamlConfiguration.loadConfiguration(file).getBoolean("rewards.guide.enabled"));
    }
}
