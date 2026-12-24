package org.enthusia.tags;

import org.enthusia.tags.advancements.domain.ProviderRewardEvidence;
import org.enthusia.tags.cosmetics.CosmeticDefinition;
import org.enthusia.tags.cosmetics.CosmeticType;
import org.enthusia.tags.rewards.RewardActionType;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DuelCollectionTest {
    private static final Set<String> CATEGORIES = Set.of("kill", "death", "trail", "projectile", "kill_message", "join", "quit");
    private final TagRegistry registry = new TagRegistry();
    private final Map<String, CosmeticDefinition> cosmetics = new HashMap<>();
    private final Map<String, KothCollection.Bundle> gates = new HashMap<>();

    @Test void onlyTheHardestMilestonesHaveTitlesAndEffects() {
        assertTrue(DuelCollection.install(registry, CATEGORIES, cosmetics, gates, false));
        assertEquals(Set.of("duels_last_standing", "duels_apex", "duels_unbroken", "duels_pit_champion", "duels_eternal_champion"),
            registry.getAll().stream().map(TagDefinition::getId).collect(java.util.stream.Collectors.toSet()));
        assertEquals(Set.of("duels_join_apex", "duels_quit_apex", "duels_join_eternal", "duels_quit_eternal"),
            cosmetics.values().stream().filter(e -> e.getType() == CosmeticType.JOIN_MESSAGE || e.getType() == CosmeticType.QUIT_MESSAGE)
                .map(CosmeticDefinition::getId).collect(java.util.stream.Collectors.toSet()));
        assertEquals(8, cosmetics.size());
        assertEquals(cosmetics.keySet(), gates.keySet());
        for (TagDefinition tag : registry.getAll()) {
            String title = title(tag);
            assertTrue(tag.getId().startsWith("duels_"));
            assertEquals(title, TagTextFormat.plainText(tag.getTagText()));
            assertNotEquals(tag.animation().frame(0), tag.animation().frame(1000));
            assertEquals(title, TagTextFormat.plainText(tag.animation().frame(1000)));
        }
        Set<CosmeticType> types = new HashSet<>();
        cosmetics.values().forEach(effect -> {
            types.add(effect.getType());
            assertEquals("enthusia.cosmetics.use", effect.getPermission());
            if (effect.getType() == CosmeticType.KILL_MESSAGE)
                assertTrue(effect.getMessage().contains("{killer}") && effect.getMessage().contains("{victim}"), effect.getId());
            if (effect.getType() == CosmeticType.JOIN_MESSAGE || effect.getType() == CosmeticType.QUIT_MESSAGE)
                assertTrue(effect.getMessage().contains("{prefix}{player}"), effect.getId());
            if (effect.getType() == CosmeticType.JOIN_MESSAGE) {
                assertTrue(effect.getMessage().startsWith("&a+ "), "default arrival colour: " + effect.getId());
                assertTrue(effect.getMessage().chars().allMatch(c -> c < 128), "no symbols in arrivals: " + effect.getId());
            }
            if (effect.getType() == CosmeticType.QUIT_MESSAGE) {
                assertTrue(effect.getMessage().startsWith("&c- "), "default departure colour: " + effect.getId());
                assertTrue(effect.getMessage().chars().allMatch(c -> c < 128), "no symbols in departures: " + effect.getId());
            }
        });
        assertEquals(Set.of(CosmeticType.DEATH_PARTICLE, CosmeticType.KILL_MESSAGE,
            CosmeticType.JOIN_MESSAGE, CosmeticType.QUIT_MESSAGE), types);
    }

    @Test void apexArrivesFromAndReturnsToTheVoid() {
        assertTrue(DuelCollection.install(registry, CATEGORIES, cosmetics, gates, false));
        assertEquals("+ {prefix}{player} rises from the void.", plain("duels_join_apex"));
        assertEquals("- {prefix}{player} returns to the void.", plain("duels_quit_apex"));
    }

    private String plain(String id) {
        return cosmetics.get(id).getMessage().replaceAll("&(#[0-9A-Fa-f]{6}|[0-9a-fk-or])", "");
    }

    @Test void pitChampionPromisesOnlyItsTitle() {
        assertTrue(DuelCollection.install(registry, CATEGORIES, cosmetics, gates, false));
        for (TagDefinition tag : registry.getAll()) {
            boolean extras = gates.values().stream().anyMatch(b -> b.tag() == tag);
            assertEquals(!tag.getId().equals("duels_pit_champion"), extras, tag.getId());
            assertEquals(extras, tag.getDescription().contains("&7Also unlocks:"), tag.getId());
        }
        for (var reward : DuelCollection.rewards(registry)) {
            assertEquals(!reward.getName().endsWith("Pit Champion"),
                String.join(" ", reward.getDescription()).contains("effects"), reward.getName());
        }
    }

    private static String title(TagDefinition tag) {
        return Map.of("duels_last_standing", "Last Standing", "duels_apex", "Apex", "duels_unbroken", "Unbroken",
            "duels_pit_champion", "Pit Champion", "duels_eternal_champion", "Eternal Champion").get(tag.getId());
    }

    @Test void rewardsPayOnlyTheirTitleForOneVerifiedMilestone() {
        var rewards = DuelCollection.rewards(registry);
        assertEquals(5, rewards.size());
        Set<String> milestones = new HashSet<>();
        for (var reward : rewards) {
            var rule = reward.getCriteria().getFirst();
            assertEquals(1, reward.getCriteria().size());
            assertTrue(ProviderRewardEvidence.supportsCounter(rule.getKey()), rule.getKey());
            assertTrue(milestones.add(rule.getKey()));
            assertEquals(1, rule.getAmount());
            assertEquals(1, reward.getActions().size());
            assertEquals(RewardActionType.TAG, reward.getActions().getFirst().getType());
            assertEquals("advancements", reward.getCategory());
        }
    }

    @Test void administratorsKeepConflictingIds() {
        var own = new TagDefinition("duels_apex", "Mine", "Mine", org.bukkit.Material.PAPER, List.of());
        registry.register(own);
        assertFalse(DuelCollection.install(registry, CATEGORIES, cosmetics, gates, false));
        assertSame(own, registry.get("duels_apex"));
        assertEquals(1, registry.getAll().size());
        assertTrue(cosmetics.isEmpty());
        assertTrue(DuelCollection.rewards(registry).isEmpty());
    }

    @Test void reinstallAndUnregisterLeaveNothingBehind() {
        assertTrue(DuelCollection.install(registry, CATEGORIES, cosmetics, gates, true));
        DuelCollection.unregister(registry);
        assertTrue(registry.getAll().isEmpty());
        cosmetics.clear();
        assertTrue(DuelCollection.install(registry, CATEGORIES, cosmetics, gates, false));
        assertFalse(DuelCollection.install(registry, Set.of("kill"), new HashMap<>(), new HashMap<>(), false));
    }

    @Test void packTitlesAreAnimatedArtworkWithReadableFallbackAndMatchingFiles() throws Exception {
        assertTrue(DuelCollection.install(registry, CATEGORIES, cosmetics, gates, true));
        Path pack = Path.of("resource-pack/assets/duels");
        var language = com.google.gson.JsonParser.parseString(Files.readString(pack.resolve("lang/en_us.json"))).getAsJsonObject();
        assertEquals(5, language.size());
        for (String folder : List.of("font", "textures")) {
            try (var files = Files.list(pack.resolve(folder))) { assertEquals(5, files.count(), folder); }
        }
        for (TagDefinition tag : registry.getAll()) {
            String name = tag.getId().substring("duels_".length());
            assertEquals(16, new HashSet<>(tag.animation().frames()).size(), name);
            assertEquals(title(tag),
                TagTextFormat.plainText(tag.getTagText()));
            assertEquals("%s", language.get("duels.title." + name).getAsString());
            var provider = com.google.gson.JsonParser.parseString(Files.readString(pack.resolve("font/" + name + ".json")))
                .getAsJsonObject().getAsJsonArray("providers").get(0).getAsJsonObject();
            var rows = provider.getAsJsonArray("chars");
            var image = javax.imageio.ImageIO.read(pack.resolve("textures/" + name + ".png").toFile());
            assertEquals(16, rows.size());
            assertEquals(0, image.getHeight() % 16);
            assertTrue(image.getWidth() <= 256 && image.getHeight() / 16 <= 256, name);
            for (int i = 0; i < 16; i++) {
                String glyph = rows.get(i).getAsString();
                assertTrue(tag.animation().frames().stream().anyMatch(frame -> frame.contains(glyph)), name + i);
            }
        }
    }
}
