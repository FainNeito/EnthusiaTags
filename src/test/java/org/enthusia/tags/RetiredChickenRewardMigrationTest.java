package org.enthusia.tags;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.enthusia.tags.rewards.RewardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RetiredChickenRewardMigrationTest {
    private static final String REWARDS = "rewards.yml";
    private static final Set<String> RETIRED = Set.of("died_to_chicken", "chicken_incident");

    @TempDir Path directory;

    @Test void freshCatalogueOmitsTheImpossibleCardsButKeepsTheOldTagDefinition() throws Exception {
        var rewards = bundled(REWARDS);
        assertEquals(10, rewards.getInt("config-version"));
        for (String id : RETIRED) assertFalse(rewards.contains("rewards." + id));
        assertTrue(bundled("config.yml").isConfigurationSection("tags.died_to_chicken"));
    }

    @ParameterizedTest
    @ValueSource(ints = {8, 9})
    void savedUpgradeBacksUpAndRemovesOnlyTheKnownCardsFromTheLoadedCatalogue(int version) throws Exception {
        var file = directory.resolve(REWARDS);
        var config = bundled(REWARDS);
        config.set("config-version", version);
        addCard(config, "died_to_chicken", "c1", "r1");
        addCard(config, "chicken_incident", "cause", "tag");
        addCard(config, "chicken_incident_custom", "custom", "tag");
        config.set("rewards.custom_kill.criteria.c1.type", "KILLS_TOTAL");
        config.set("rewards.custom_kill.criteria.c1.amount", 2);
        config.save(file.toFile());
        var old = Files.readAllBytes(file);
        var originalIds = config.getConfigurationSection("rewards").getKeys(false);
        var otherChickenCard = config.getConfigurationSection("rewards.chicken_incident_custom").getValues(true);

        var plugin = mock(EnthusiaTagsPlugin.class);
        when(plugin.getDataFolder()).thenReturn(directory.toFile());
        when(plugin.getConfig()).thenReturn(bundled("config.yml"));
        when(plugin.getLogger()).thenReturn(Logger.getLogger("retired-chicken-reward"));
        when(plugin.getResource(REWARDS)).thenAnswer(call -> getClass().getResourceAsStream("/" + REWARDS));
        var migration = new ConfigMigrator(plugin);
        migration.migrate(REWARDS, new ConfigMigrator.MigrationReport());
        try (var backups = Files.list(directory.resolve("backups"))) {
            assertArrayEquals(old, Files.readAllBytes(backups.findFirst().orElseThrow()));
        }

        var upgraded = YamlConfiguration.loadConfiguration(file.toFile());
        assertEquals(10, upgraded.getInt("config-version"));
        var expected = new java.util.HashSet<>(originalIds);
        expected.removeAll(RETIRED);
        assertEquals(expected, upgraded.getConfigurationSection("rewards").getKeys(false));
        assertEquals(values(otherChickenCard), values(upgraded.getConfigurationSection("rewards.chicken_incident_custom").getValues(true)));
        assertEquals(2, upgraded.getInt("rewards.custom_kill.criteria.c1.amount"));

        assertTrue(HolidayTagCatalog.ensureInstalled(plugin));
        var monitor = new PerformanceMonitor(null);
        var tags = new TagService(plugin, null, monitor);
        var loadTags = TagService.class.getDeclaredMethod("loadConfigTags");
        loadTags.setAccessible(true);
        loadTags.invoke(tags);
        assertNotNull(tags.getRegistry().get("died_to_chicken"));
        var service = new RewardService(plugin, tags, null, monitor);
        var load = RewardService.class.getDeclaredMethod("loadConfig");
        load.setAccessible(true);
        load.invoke(service);
        assertEquals(expected, service.getRewards().keySet());

        var once = Files.readAllBytes(file);
        migration.migrate(REWARDS, new ConfigMigrator.MigrationReport());
        assertArrayEquals(once, Files.readAllBytes(file));
    }

    private static Map<String, Object> values(Map<String, Object> values) {
        var scalar = new java.util.HashMap<>(values);
        scalar.values().removeIf(org.bukkit.configuration.ConfigurationSection.class::isInstance);
        return scalar;
    }

    private static void addCard(YamlConfiguration config, String id, String criterion, String action) {
        var path = "rewards." + id;
        config.set(path + ".name", id);
        config.set(path + ".icon", "CHICKEN");
        config.set(path + ".criteria." + criterion + ".type", "DEATH_CAUSE_COUNT");
        config.set(path + ".criteria." + criterion + ".key", "chicken");
        config.set(path + ".criteria." + criterion + ".amount", 1);
        config.set(path + ".rewards." + action + ".type", "TAG");
        config.set(path + ".rewards." + action + ".id", "died_to_chicken");
    }

    private YamlConfiguration bundled(String resource) throws Exception {
        try (var reader = new InputStreamReader(getClass().getResourceAsStream("/" + resource), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }
}
