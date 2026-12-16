package org.enthusia.tags.rewards;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CosmeticMilestoneTest {
    @Test void everyCardCrossesItsExistingGameplayCounterAndGrantsOnlyRegisteredCosmetics() {
        var rewards = resource("rewards.yml");
        var catalog = resource("cosmetics.yml");
        var entitlements = resource("menu-sources.yml").getConfigurationSection("definitions");
        Set<String> reserved = new HashSet<>();
        for (String key : entitlements.getKeys(false)) {
            reserved.addAll(entitlements.getStringList(key + ".cosmetics"));
            reserved.addAll(entitlements.getStringList(key + ".active-cosmetics"));
        }
        var plugin = mock(JavaPlugin.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("cosmetic-milestones"));
        var service = spy(new RewardService(plugin, null, null, new PerformanceMonitor(null)));
        doReturn(true).when(service).isAvailable();
        var player = mock(Player.class);
        var playerId = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(playerId);

        Set<String> grants = new HashSet<>();
        int cards = 0;
        for (String id : rewards.getConfigurationSection("rewards").getKeys(false)) {
            if (!id.startsWith(CosmeticMilestoneMigration.PREFIX)) continue;
            cards++;
            String root = "rewards." + id;
            assertEquals("cosmetic_milestones", rewards.getString(root + ".category"));
            assertFalse(RewardService.announceCompletionFlag(rewards.getConfigurationSection("rewards"), id));
            var criteria = service.loadCriteria(rewards.getConfigurationSection(root + ".criteria"));
            assertEquals(1, criteria.size(), id);
            var criterion = criteria.getFirst();
            assertTrue(criterion.isValid(), id);
            for (int d : new int[] {-1, 0, 1}) {
                int value = (int) criterion.getAmount() + d;
                var snapshot = new RewardService.ProgressSnapshot(0, new java.util.HashMap<>());
                if (criterion.getType() == RewardCriterionType.PROJECTILE_HITS) {
                    doReturn((long) value).when(service).getCounter(playerId, "projectile_hits");
                }
                if (criterion.getType() == RewardCriterionType.STEPS_WALKED) {
                    when(player.getStatistic(Statistic.WALK_ONE_CM)).thenReturn(value * 100);
                } else if (criterion.getSourceType() == RewardSourceType.BUKKIT_STAT_MATERIAL) {
                    when(player.getStatistic(criterion.getStatistic(), criterion.getMaterial())).thenReturn(value);
                } else if (criterion.getType() == RewardCriterionType.KILLS_TOTAL) {
                    doReturn((long) value).when(service).getCounter(playerId, KillFarmLimiter.TRUSTED_KILL_COUNTER);
                } else if (criterion.getSourceType() == RewardSourceType.BUKKIT_STAT) {
                    when(player.getStatistic(criterion.getStatistic())).thenReturn(value);
                }
                assertEquals(value, service.getProgress(player, criterion, snapshot), id);
            }
            var actions = rewards.getConfigurationSection(root + ".rewards");
            assertFalse(actions.getKeys(false).isEmpty(), id);
            for (String key : actions.getKeys(false)) {
                String permission = catalog.getString("cosmetics." + key + ".permission");
                assertEquals("enthusia.cosmetics." + key, permission);
                assertEquals(permission, RewardCommandDelivery.findLiteralGrant(actions.getString(key + ".id")));
                assertEquals("COMMAND", actions.getString(key + ".type"));
                assertFalse(actions.getString(key + ".label").isBlank());
                assertFalse(reserved.contains(key), key);
                assertFalse(key.startsWith("original_") || key.startsWith("koth_") || key.startsWith("ny2027_"));
                assertTrue(grants.add(key), key);
            }
        }
        assertEquals(16, cards);
        assertEquals(64, grants.size());
        assertEquals("trail", catalog.getString("cosmetics.heartbeat.category"));
    }

    @Test void upgradeAddsOnlyMissingDirectGrantsAndNeverOverwritesExistingCards() throws Exception {
        var target = new YamlConfiguration();
        target.loadFromString("""
            rewards:
              server_custom:
                name: Custom
                rewards:
                  grant:
                    type: COMMAND
                    id: "lp user %player% permission set enthusia.cosmetics.join_bold true"
              COSMETIC_MILESTONE_TOTEM:
                name: Install-specific collision
            """);
        var bundled = resource("rewards.yml");
        assertEquals(15, CosmeticMilestoneMigration.addMissing(target, bundled));
        assertEquals("Install-specific collision", target.getString("rewards.COSMETIC_MILESTONE_TOTEM.name"));
        assertEquals("Custom", target.getString("rewards.server_custom.name"));
        String saved = target.saveToString();
        target.loadFromString(saved);
        assertFalse(target.contains("rewards.cosmetic_milestone_first_steps.rewards.join_bold"));
        assertTrue(target.contains("rewards.cosmetic_milestone_first_steps.rewards.trail_spark.id"));
        assertEquals(0, CosmeticMilestoneMigration.addMissing(target, bundled));
        assertEquals(saved, target.saveToString());
    }

    @Test void onlyCompletePublicClaimsAreAdvertised() {
        var service = spy(new RewardService(mock(JavaPlugin.class), null, null, new PerformanceMonitor(null)));
        doReturn(true).when(service).isAvailable();
        String node = "enthusia.cosmetics.join_bold";
        var grant = new RewardAction(RewardActionType.COMMAND,
            "lp user %player% permission set " + node + " true", 1, "Bold");
        var invalid = new RewardAction(RewardActionType.MONEY, "", -1, "Broken");
        var missingVault = new RewardAction(RewardActionType.MONEY, "", 2, "Gold");
        var working = source("working", grant);
        doReturn(java.util.Map.of("working", working,
            "broken", source("broken", grant, invalid),
            "private", source("private", grant).withHiddenUntilEarned(true),
            "offline", source("offline", grant, missingVault))).when(service).getRewards();
        assertEquals(java.util.List.of(working), service.publicCosmeticSources(node));
        doReturn(false).when(service).isAvailable();
        assertTrue(service.publicCosmeticSources(node).isEmpty());
    }

    private static RewardDefinition source(String id, RewardAction... actions) {
        var criterion = new RewardCriterion(RewardCriterionType.KILLS_TOTAL, 35, null, "", 0, "PvP");
        return new RewardDefinition(id, id, java.util.List.of(), null, java.util.List.of(criterion),
            java.util.List.of(actions), "cosmetic_milestones");
    }

    private YamlConfiguration resource(String name) {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
            getClass().getClassLoader().getResourceAsStream(name), StandardCharsets.UTF_8));
    }
}
