package org.enthusia.tags;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.enthusia.tags.cosmetics.CosmeticDefinition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KothCollectionTest {
    private final TagRegistry registry = new TagRegistry();
    private final Map<String, CosmeticDefinition> cosmetics = new HashMap<>();
    private final Map<String, KothCollection.Bundle> gates = new HashMap<>();
    private final Set<String> categories = Set.of("kill", "death", "kill_message", "join", "quit");

    @Test void exactlyThreeReadableAnimatedTagsAndNineCosmeticsWithoutReservedContent() {
        assertTrue(KothCollection.install(registry, categories, cosmetics, gates, false));
        assertEquals(6, registry.getAll().size());
        assertEquals(12, cosmetics.size());
        assertEquals(cosmetics.keySet(), gates.keySet());
        var expected = Map.of("koth_first_ascent", "First Ascent", "koth_contender", "\u2620 Contender \u2620",
            "koth_veteran", "\u2620\u2620 Warzone Veteran \u2620\u2620");
        for (TagDefinition tag : registry.getAll()) {
            if (tag.getId().startsWith("koth_crown_")) continue;
            String name = expected.get(tag.getId());
            assertNotNull(name);
            assertEquals(name, TagTextFormat.plainText(tag.getTagText()));
            assertEquals(3,
                gates.values().stream().filter(b -> b.tag() == tag).count());
            assertNotEquals(tag.animation().frame(0), tag.animation().frame(250));
            for (int i=0; i<16; i++) assertEquals(name, TagTextFormat.plainText(tag.animation().frame(i * 250L)));
            assertEquals(tag.animation().frame(0), tag.animation().frame(12000));
        }
        cosmetics.forEach((id,effect) -> {
            assertEquals("enthusia.cosmetics.use", effect.getPermission());
            assertTrue(gates.get(id).effects().contains(effect));
            assertTrue(effect.getParticle() != null || effect.getMessage() != null);
            assertNull(effect.getItem());
            assertTrue(effect.getCount() <= ("kill".equals(effect.getCategory()) ? 24 : 15));
        });
    }

    @Test void crownWinTiersEachUnlockOnlyTheirOwnMessages() {
        assertTrue(KothCollection.install(registry, categories, cosmetics, gates, false));
        TagDefinition crown = registry.get("koth_crown_of_sorrow");
        assertEquals("Crown of Sorrow", TagTextFormat.plainText(crown.getTagText()));
        assertTrue(crown.getTagText().contains("<#DCD3B3>") && crown.getTagText().contains("<#C4382C>"));
        var word = net.kyori.adventure.text.Component.text("Given", net.kyori.adventure.text.format.TextColor.color(0xC4382C));
        assertNotNull(CrownTremble.shadowed(word).shadowColor());
        assertNull(CrownTremble.shadowed(net.kyori.adventure.text.Component.text("plain")).shadowColor());
        var expected = Map.of("koth_crown_of_sorrow", java.util.List.of(),
            "koth_crown_still_warm", java.util.List.of("join", "quit"),
            "koth_crown_given", java.util.List.of("kill_message"));
        expected.forEach((id, categoriesUnlocked) -> assertEquals(categoriesUnlocked, gates.entrySet().stream()
            .filter(e -> e.getValue().tag() == registry.get(id))
            .map(e -> cosmetics.get(e.getKey()).getCategory()).sorted().toList()));
        assertTrue(KothCollection.installedTitle(crown));
        assertTrue(String.join("\n", crown.getDescription()).contains("/koth claims"));
        KothCollection.unregister(registry);
        assertNull(registry.get("koth_crown_of_sorrow"));
    }

    @Test void everyTitleNamesItsSourceAndRoutesWithoutFreezingTheOperatorsArenaScope() {
        var goals = Map.of("koth_first_ascent", "1 win | 1 rival side",
            "koth_contender", "5 wins | 3 rival sides", "koth_veteran", "25 wins | 10 rival sides");
        var time = Map.of("koth_first_ascent", "1 UTC day | 2m scoring",
            "koth_contender", "3 UTC days | 30m scoring", "koth_veteran", "14 UTC days | 3h scoring");
        for (boolean pack : new boolean[]{false, true}) {
            TagRegistry fresh = new TagRegistry();
            assertTrue(KothCollection.install(fresh, categories, new HashMap<>(), new HashMap<>(), pack));
            goals.forEach((id, goal) -> {
                String lore = String.join("\n", fresh.get(id).getDescription());
                assertTrue(lore.contains("Public KOTH"));
                assertTrue(lore.contains(goal));
                assertTrue(lore.contains(time.get(id)));
                assertTrue(lore.contains("/koth challenges"));
                assertTrue(lore.contains("/koth claims"));
                assertFalse(lore.contains("across "));
            });
        }
    }

    @Test void optionalPackFontsMatchBothChosenDesignsAndLeaveTheReservedQuestOut() {
        assertTrue(KothCollection.install(registry, categories, cosmetics, gates, true));
        Map.of("koth_first_ascent", "germaniaone", "koth_contender", "medievalsharp",
            "koth_veteran", "unifrakturcook").forEach((id, font) -> {
            TagDefinition tag = registry.get(id);
            assertTrue(tag.getTagText().contains("<font:enthusia:koth/" + font + ">"));
            assertTrue(tag.animation().frame(250).contains("<font:enthusia:koth/" + font + ">"));
            assertEquals(TagTextFormat.plainText(tag.getTagText()), TagTextFormat.plainText(tag.animation().frame(250)));
        });
        KothCollection.unregister(registry);
        assertTrue(registry.getAll().isEmpty());
    }

    @Test void customIdsAndMissingCategoriesBlockTheEntireInstallWithoutReplacement() {
        assertFalse(KothCollection.install(registry, Set.of("kill"), cosmetics, gates, false));
        assertTrue(registry.getAll().isEmpty());
        var existing = new TagDefinition("KOTH_VETERAN", "mine", "mine", Material.PAPER, java.util.List.of());
        registry.register(existing);
        assertFalse(KothCollection.install(registry, categories, cosmetics, gates, false));
        KothCollection.unregister(registry);
        assertSame(existing, registry.get("koth_veteran"));
        assertTrue(cosmetics.isEmpty());
        assertTrue(gates.isEmpty());
        registry.clear();
        cosmetics.put("koth_last_light", null);
        assertFalse(KothCollection.install(registry, categories, cosmetics, gates, false));
        assertTrue(registry.getAll().isEmpty());
        assertEquals(1, cosmetics.size());
    }
}
