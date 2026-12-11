package org.enthusia.tags;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RewardAnnouncementMigrationTest {
    private static final List<String> PUBLIC_IDS = List.of(
        "namemc_trailmark", "vote_1", "vote_25", "vote_50", "vote_100", "vote_250", "vote_500", "vote_1000");

    @TempDir Path directory;

    @Test void bundledVotesAndNameMcAreExplicitlyPublicButPrestigeRemainsQuiet() throws Exception {
        try (var input = new InputStreamReader(getClass().getResourceAsStream("/rewards.yml"), StandardCharsets.UTF_8)) {
            var yaml = YamlConfiguration.loadConfiguration(input);
            assertEquals(10, yaml.getInt("config-version"));
            for (String id : PUBLIC_IDS) assertEquals(true, yaml.get(flag(id)), id);
            for (int tier = 1; tier <= 6; tier++) assertEquals(false, yaml.get(flag("prestige_" + tier)));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 8})
    void v9UpdatesOnlyExistingVotingFlagsAndPreservesSubsequentOptOuts(int previous) throws Exception {
        var file = directory.resolve("rewards.yml").toFile();
        var existing = new YamlConfiguration();
        existing.set("config-version", previous);
        PUBLIC_IDS.forEach(id -> existing.set(flag(id), false));
        existing.set("rewards.vote_1.name", "Keep this custom title");
        existing.set("rewards.vote_1.criteria.votes.amount", 2);
        // Older saved catalogues may have removed a stock record; production-like v8 has all eight.
        if (previous == 7) existing.set("rewards.vote_1000", null);
        existing.set(flag("prestige_1"), false);
        existing.set(flag("vote_custom"), false);
        existing.save(file);
        String original = Files.readString(file.toPath());

        var plugin = mock(JavaPlugin.class);
        when(plugin.getDataFolder()).thenReturn(directory.toFile());
        when(plugin.getResource("rewards.yml")).thenAnswer(call -> getClass().getResourceAsStream("/rewards.yml"));
        var migrator = new ConfigMigrator(plugin);
        migrator.migrate("rewards.yml", new ConfigMigrator.MigrationReport());

        var current = YamlConfiguration.loadConfiguration(file);
        assertEquals(10, current.getInt("config-version"));
        for (String id : PUBLIC_IDS) {
            if (previous == 7 && "vote_1000".equals(id)) {
                assertFalse(current.contains("rewards.vote_1000"));
            } else {
                assertEquals(true, current.get(flag(id)), id);
            }
        }
        assertEquals(false, current.get(flag("prestige_1")));
        assertEquals(false, current.get(flag("vote_custom")));
        assertEquals("Keep this custom title", current.getString("rewards.vote_1.name"));
        assertEquals(2, current.getInt("rewards.vote_1.criteria.votes.amount"));
        try (var backups = Files.list(directory.resolve("backups"))) {
            assertEquals(original, Files.readString(backups.findFirst().orElseThrow()));
        }

        current.set("config-version", 9);
        current.set(flag("vote_1"), false);
        current.save(file);
        migrator.migrate("rewards.yml", new ConfigMigrator.MigrationReport());
        assertEquals(false, YamlConfiguration.loadConfiguration(file).get(flag("vote_1")));
        var optedOut = Files.readString(file.toPath());
        migrator.migrate("rewards.yml", new ConfigMigrator.MigrationReport());
        assertEquals(optedOut, Files.readString(file.toPath()));
    }

    private static String flag(String id) {
        return "rewards." + id + ".announce-completion";
    }
}
