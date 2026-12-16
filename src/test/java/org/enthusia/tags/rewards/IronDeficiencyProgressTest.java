package org.enthusia.tags.rewards;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.enthusia.tags.PerformanceMonitor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IronDeficiencyProgressTest {
    private static final String PATH = "rewards.iron_deficiency.criteria";
    // Historical saved rewards.yml v8: exact criteria shape, no explicit source.
    private static final String SAVED_V8 = """
        config-version: 8
        rewards:
          iron_deficiency:
            category: mining
            name: '&fIron Deficiency'
            description:
            - '&7Mine 500 iron ore.'
            icon: IRON_ORE
            criteria:
              c1:
                type: CUSTOM_COUNTER
                key: iron_ore_mined
                amount: 500
            rewards:
              r1:
                type: TAG
                id: iron_deficiency
        """;

    @Test void bundledAndSavedV8CountBothOresWithoutLosingRegularIronProgress() throws Exception {
        RewardService service = service(null);
        Player player = player(UUID.randomUUID());
        var configs = List.of(bundled(), saved());
        for (var config : configs) {
            var criterion = criterion(service, config);
            assertTrue(criterion.isValid());
            assertEquals(500, criterion.getAmount());
            assertEquals(RewardSourceType.BUKKIT_STAT_IRON_ORE_TOTAL, criterion.getSourceType());
            when(player.getStatistic(Statistic.MINE_BLOCK, Material.IRON_ORE)).thenReturn(475);
            when(player.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE_IRON_ORE)).thenReturn(0);
            assertEquals(475, service.getProgress(player, criterion, snapshot()));
            when(player.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE_IRON_ORE)).thenReturn(25);
            assertEquals(500, service.getProgress(player, criterion, snapshot()));
        }
    }

    @Test void existingClaimIsUnchangedAndExplicitSourceOverridesRemainAuthoritative(@TempDir Path directory) throws Exception {
        UUID id = UUID.randomUUID();
        var original = new RewardStorage.StoredRewardData(Set.of("iron_deficiency"),
            Map.of(NaturalBlockPolicy.counterKey(Material.IRON_ORE), 3L,
                NaturalBlockPolicy.counterKey(Material.DEEPSLATE_IRON_ORE), 7L),
            Map.of("reward-delivery:iron_deficiency", "CLAIMED"), 8L);
        var storage = new RewardStorage(directory.resolve("rewards.db").toFile(), new PerformanceMonitor(null));
        storage.init();
        try {
            storage.saveNow(id, original);
            var service = service(storage);
            service.preloadPlayerBlocking(id);
            Player player = player(id);
            when(player.getStatistic(Statistic.MINE_BLOCK, Material.IRON_ORE)).thenReturn(470);
            when(player.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE_IRON_ORE)).thenReturn(30);
            var config = saved();
            var reward = new RewardDefinition("iron_deficiency", "Iron Deficiency", List.of(),
                Material.IRON_ORE, List.of(criterion(service, config)), List.of(), "mining");
            assertEquals(RewardStatus.CLAIMED, service.evaluate(player, reward, snapshot()).status());
            assertEquals(1000, service.getAdvancementProgress(player, reward));

            config.set(PATH + ".c1.source", "CUSTOM_COUNTER");
            assertEquals(10, service.getProgress(player, criterion(service, config), snapshot()));

            config.set(PATH + ".c1.source", "BUKKIT_STAT_MATERIAL");
            config.set(PATH + ".c1.statistic", "MINE_BLOCK");
            config.set(PATH + ".c1.material", "IRON_ORE");
            assertEquals(470, service.getProgress(player, criterion(service, config), snapshot()));

            config.set("rewards.other.criteria.c1.type", "CUSTOM_COUNTER");
            config.set("rewards.other.criteria.c1.key", "iron_ore_mined");
            var other = service.loadCriteria(config.getConfigurationSection("rewards.other.criteria")).getFirst();
            assertEquals(470, service.getProgress(player, other, snapshot()));
            assertEquals(original, storage.loadNow(id));
        } finally {
            storage.close();
        }
    }

    private static RewardService service(RewardStorage storage) {
        var plugin = mock(JavaPlugin.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("iron-deficiency"));
        when(plugin.isEnabled()).thenReturn(true);
        var monitor = new PerformanceMonitor(null);
        var service = spy(storage == null ? new RewardService(plugin, null, null, monitor)
            : new RewardService(plugin, null, null, monitor, storage));
        doReturn(true).when(service).isAvailable();
        return service;
    }

    private static Player player(UUID id) {
        var player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        return player;
    }

    private static RewardService.ProgressSnapshot snapshot() {
        return new RewardService.ProgressSnapshot(0, new HashMap<>());
    }

    private static RewardCriterion criterion(RewardService service, YamlConfiguration config) {
        return service.loadCriteria(config.getConfigurationSection(PATH)).getFirst();
    }

    private static YamlConfiguration bundled() throws Exception {
        try (var reader = new InputStreamReader(
            IronDeficiencyProgressTest.class.getResourceAsStream("/rewards.yml"), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    private static YamlConfiguration saved() throws Exception {
        var config = new YamlConfiguration();
        config.loadFromString(SAVED_V8);
        return config;
    }
}
