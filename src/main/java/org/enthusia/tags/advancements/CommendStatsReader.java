package org.enthusia.tags.advancements;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.enthusia.tags.advancements.domain.ReputationMilestoneProgress;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Strict read-only adapter for EnthusiaCommend advancement evidence in data.yml. */
final class CommendStatsReader {
    static Map<UUID, ReputationMilestoneProgress.Stats> parse(String yaml) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(yaml);
        ConfigurationSection evidence = config.getConfigurationSection("advancementEvidence");
        if (evidence == null && config.contains("advancementEvidence")) {
            throw new IllegalArgumentException("Invalid advancementEvidence section");
        }
        if (evidence == null) {
            Object version = config.get("dataVersion");
            if (version instanceof Integer value && value >= 9) {
                return value == 9 ? currentScores(config) : Map.of();
            }
            throw new IllegalArgumentException("Missing advancementEvidence section");
        }

        Map<UUID, ReputationMilestoneProgress.Stats> result = new HashMap<>();
        for (String key : evidence.getKeys(false)) {
            UUID playerId = UUID.fromString(key);
            if (!playerId.toString().equalsIgnoreCase(key)) {
                throw new IllegalArgumentException("Invalid player UUID");
            }
            ConfigurationSection player = evidence.getConfigurationSection(key);
            if (player == null) {
                throw new IllegalArgumentException("Invalid reputation evidence record");
            }
            if (result.putIfAbsent(playerId, parsePlayer(player)) != null) {
                throw new IllegalArgumentException("Duplicate player UUID in reputation evidence");
            }
        }
        return Map.copyOf(result);
    }
    // The pairs build also writes schema 9, but has no advancementEvidence.
    // Only current records prove progress. Never infer a past recovery or replay removed reps.
    private static Map<UUID, ReputationMilestoneProgress.Stats> currentScores(YamlConfiguration config) {
        Map<UUID, Integer> scores = new HashMap<>();
        Map<UUID, Map<String, Integer>> positive = new HashMap<>();
        ConfigurationSection players = section(config, "players");
        if (players != null) {
            for (String key : players.getKeys(false)) {
                UUID id = playerId(key);
                if (!(players.get(key + ".score") instanceof Integer score)
                    || scores.putIfAbsent(id, score) != null) {
                    throw new IllegalArgumentException("Invalid or duplicate player score");
                }
            }
        }
        ConfigurationSection entries = section(config, "commendations");
        if (entries != null) {
            for (String key : entries.getKeys(false)) {
                ConfigurationSection entry = entries.getConfigurationSection(key);
                if (entry == null) throw new IllegalArgumentException("Invalid commendation");
                if (!bool(entry.get("positive"))) continue;
                UUID id = playerId(entry.getString("target"));
                int points = nonNegative(entry.get("scoreValue"));
                if (points == 0) continue;
                positive.computeIfAbsent(id, ignored -> new HashMap<>())
                    .merge(entry.getString("category", ""), points, Math::addExact);
                scores.putIfAbsent(id, 0);
            }
        }
        Map<UUID, ReputationMilestoneProgress.Stats> result = new HashMap<>();
        scores.forEach((id, score) -> {
            var categories = positive.getOrDefault(id, Map.of());
            result.put(id, new ReputationMilestoneProgress.Stats(!categories.isEmpty(),
                Math.max(0, score), Math.min(0, score), false,
                categories.getOrDefault("WAS_KIND", 0), categories.getOrDefault("GAVE_ITEMS", 0),
                categories.getOrDefault("TRUSTWORTHY", 0), categories.getOrDefault("GOOD_STALL", 0)));
        });
        return Map.copyOf(result);
    }

    private static ConfigurationSection section(ConfigurationSection root, String name) {
        var section = root.getConfigurationSection(name);
        if (section == null && root.contains(name)) throw new IllegalArgumentException("Invalid " + name);
        return section;
    }

    private static UUID playerId(String key) {
        if (key == null) throw new IllegalArgumentException("Missing player UUID");
        UUID id = UUID.fromString(key);
        if (!id.toString().equalsIgnoreCase(key)) throw new IllegalArgumentException("Invalid player UUID");
        return id;
    }

    private static ReputationMilestoneProgress.Stats parsePlayer(ConfigurationSection player) {
        boolean positiveReceived = bool(player.get("positiveReceived"));
        int maxOverall = nonNegative(player.get("maxOverall"));
        int minOverall = nonPositive(player.get("minOverall"));
        boolean recovered = bool(player.get("recoveredFromSevere"));

        ConfigurationSection categories = player.getConfigurationSection("categoryMax");
        if (categories == null && player.contains("categoryMax")) {
            throw new IllegalArgumentException("Invalid categoryMax section");
        }
        return new ReputationMilestoneProgress.Stats(
            positiveReceived,
            maxOverall,
            minOverall,
            recovered,
            category(categories, "WAS_KIND"),
            category(categories, "GAVE_ITEMS"),
            category(categories, "TRUSTWORTHY"),
            category(categories, "GOOD_STALL")
        );
    }

    private static int category(ConfigurationSection categories, String key) {
        if (categories == null || categories.get(key) == null) return 0;
        return nonNegative(categories.get(key));
    }

    private static boolean bool(Object value) {
        if (!(value instanceof Boolean result)) {
            throw new IllegalArgumentException("Invalid or absent reputation boolean");
        }
        return result;
    }

    private static int nonNegative(Object value) {
        if (!(value instanceof Integer result) || result < 0) {
            throw new IllegalArgumentException("Invalid or absent non-negative reputation counter");
        }
        return result;
    }

    private static int nonPositive(Object value) {
        if (!(value instanceof Integer result) || result > 0) {
            throw new IllegalArgumentException("Invalid or absent non-positive reputation counter");
        }
        return result;
    }
}
