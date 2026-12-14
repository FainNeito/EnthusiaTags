package org.enthusia.tags;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.TextColor;
import java.util.logging.Logger;
import java.util.function.UnaryOperator;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NewYearLetteringTest {
    private final EnthusiaTagsPlugin plugin = mock(EnthusiaTagsPlugin.class);
    private final YamlConfiguration config = new YamlConfiguration();

    NewYearLetteringTest() {
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("gala"));
        HolidayTagCatalog.ensureInstalled(plugin);
    }

    private TagRegistry load() throws Exception {
        var service = new TagService(plugin, mock(Messages.class), mock(PerformanceMonitor.class));
        var load = TagService.class.getDeclaredMethod("loadConfigTags");
        load.setAccessible(true);
        load.invoke(service);
        return service.getRegistry();
    }

    @Test void onlyTheTwoEventTagsUseTheGalaFontsWithLiteralFallbacks() throws Exception {
        var snapshot = config.saveToString();
        var catalog = load();
        var expected = Map.of("first_light_2027", "First Light 2027", "dawn_2027", "Dawn of '27");
        for (TagDefinition tag : catalog.getAll()) {
            String title = expected.get(tag.getId());
            if (title == null) {
                assertEquals(config.getString("tags." + tag.getId() + ".tag-text"), tag.getTagText());
                continue;
            }
            assertTrue(tag.getTagText().contains("lang_or:enthusia.newyear." + tag.getId()));
            assertTrue(tag.getDisplayName().contains("font:enthusia:newyear/"));
            assertEquals(title, TagTextFormat.plainText(tag.getDisplayName()));
            var still = TagPlaceholderRenderer.render("[{tag}] {player}", tag, "Alex", UnaryOperator.identity());
            assertEquals("[" + title + "] Alex", still.plain());
            assertTrue(still.legacy().contains(title));
            assertFalse(still.legacy().contains("enthusia."));
            assertNotNull(tag.animation());
            for (long time = 0; time < 12000; time += 50) {
                var frame = TagPlaceholderRenderer.render("[{tag}] {player}", tag, "Alex", UnaryOperator.identity(), time);
                assertEquals(still.plain(), frame.plain());
                assertTrue(frame.miniMessage().contains("font:enthusia:newyear/"));
                assertFalse(frame.miniMessage().contains("{phase}"));
            }
            assertEquals(tag.animation().frame(0L), tag.animation().frame(12000L));
            assertNotEquals(tag.animation().frame(0L), tag.animation().frame(3000L));
        }
        for (String id : expected.keySet()) assertNotNull(catalog.get(id));
        assertEquals(snapshot, config.saveToString());
    }

    @Test void bundledConfigStillContainsTheOriginalNonAsciiSymbols() throws Exception {
        try (var stream = NewYearLetteringTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(stream);
            var defaults = new YamlConfiguration();
            defaults.loadFromString(new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            assertTrue(defaults.getBoolean("new-year-2027.pack-fonts"));
            assertTrue(defaults.getString("tags.vote_250.tag-text").contains("\u25A0"));
            assertTrue(defaults.getString("tags.vote_500.tag-text").contains("\u2600"));
            assertTrue(defaults.getString("tags.pumpkin_patcher.tag-text").startsWith("\uA0A1"));
        }
    }

    @Test void rollbackAndSingleFieldOverridesDoNotApplyMotion() throws Exception {
        config.set("new-year-2027.pack-fonts", false);
        TagDefinition stock = load().get("first_light_2027");
        assertNull(stock.animation());
        assertEquals(config.getString("tags.first_light_2027.tag-text"), stock.getTagText());
        config.set("new-year-2027.pack-fonts", true);
        assertNull(NewYearLettering.afterEdit(load().get("first_light_2027")));
        config.set("tags.first_light_2027.display-name", "Test");
        config.set("tags.dawn_2027.animation-text", "");
        var loaded = load();
        assertNull(loaded.get("first_light_2027").animation());
        assertNull(loaded.get("dawn_2027").animation());
    }

    @Test void customTitlesAndMotionAreLeftAlone() throws Exception {
        config.set("tags.first_light_2027.tag-text", "<gold>Gold");
        config.set("tags.dawn_2027.animation-text", "<gradient:#333333:#ffffff:{phase}>Town</gradient>");
        var catalog = load();
        assertEquals("<gold>Gold", catalog.get("first_light_2027").getTagText());
        assertNull(catalog.get("first_light_2027").animation());
        assertEquals(config.getString("tags.dawn_2027.animation-text"), catalog.get("dawn_2027").animation().template());
        assertFalse(catalog.get("dawn_2027").getTagText().contains("lang_or"));
        config.set("tags.first_light_2027.display-name", "Operator");
        assertEquals("Operator", load().get("first_light_2027").getDisplayName());
    }

    @Test void solsticeCrossesLeftToRightAndDaybreakBloomsOutFromTheMiddle() throws Exception {
        var catalog = load();
        var sun = colors(catalog, "first_light_2027", 80, "First Light 2027");
        var dawn = colors(catalog, "dawn_2027", 120, "Dawn of '27");
        // A hot ivory core must actually travel, not just brighten the whole line.
        assertTrue(sun.getFirst().getFirst().blue() > 200);
        assertTrue(sun.get(28).get(7).blue() > 200);
        assertTrue(sun.get(56).getLast().blue() > 200);
        assertTrue(sun.get(28).getFirst().green() < 180);
        assertTrue(sun.get(28).getLast().green() < 180);
        // Dawn stays cool. The pearl splits symmetrically, unlike the sunrise crest.
        assertTrue(dawn.getFirst().get(5).red() > 225);
        assertTrue(dawn.getFirst().getFirst().red() < 170);
        assertTrue(dawn.get(60).getFirst().red() > 220);
        assertTrue(dawn.get(60).get(5).red() < 170);
        for (var line : dawn) {
            assertEquals(line, line.reversed());
            for (var ink : line) assertTrue(ink.blue() > 240);
        }
        for (var line : sun) for (var ink : line) assertTrue(ink.red() > 240);
    }

    private List<List<TextColor>> colors(TagRegistry registry, String id, int length, String title) {
        var player = new PlayerTagData();
        player.getOwnedTags().add(id);
        player.setSelectedTag(id);
        var frames = new ArrayList<List<TextColor>>();
        for (int n = 0; n < length; n++) {
            var output = CachedTagPlaceholderResolver.resolve(player, registry, false, "{tag}", "Alex",
                UnaryOperator.identity(), tag -> true, 50L * n);
            assertEquals(title, output.plain());
            assertTrue(output.legacy().contains(title));
            assertFalse(output.miniMessage().contains("shadow"));
            var line = new ArrayList<TextColor>();
            collect(TagTextFormat.deserializeCompat(output.miniMessage()), null, line);
            assertEquals(title.length(), line.size());
            frames.add(line);
        }
        assertEquals(length, new HashSet<>(frames).size());
        var motion = registry.get(id).animation();
        assertEquals(motion.frame(0), motion.frame(length * 50L));
        assertEquals(motion.frame(-1), motion.frame(length * 50L - 1));
        assertEquals(motion.frame(0), motion.frame(49));
        for (int n = 0; n < length; n++) {
            for (int i = 0; i < title.length(); i++) {
                var a = frames.get(n).get(i);
                var b = frames.get((n + 1) % length).get(i);
                // Includes the loop boundary. No flash or dark trough at chat size.
                assertTrue(Math.abs(a.red() - b.red()) <= 13);
                assertTrue(Math.abs(a.green() - b.green()) <= 13);
                assertTrue(Math.abs(a.blue() - b.blue()) <= 13);
                assertTrue(a.red() + a.green() + a.blue() >= 465);
            }
        }
        player.setVanished(true);
        assertSame(TagPlaceholderOutput.EMPTY, CachedTagPlaceholderResolver.resolve(player, registry, false,
            "{tag}", "Alex", UnaryOperator.identity(), tag -> true, 0L));
        return frames;
    }

    // Inspect the styled pack argument after actual resolution + MiniMessage round trip.
    private void collect(Component part, TextColor inherited, List<TextColor> result) {
        TextColor tint = part.color() == null ? inherited : part.color();
        if (part instanceof TranslatableComponent tr) {
            assertEquals(1, tr.arguments().size());
            collect(assertInstanceOf(Component.class, tr.arguments().getFirst().value()), tint, result);
        }
        if (part instanceof TextComponent text) {
            for (int i = 0; i < text.content().length(); i++) result.add(tint);
        }
        for (Component child : part.children()) collect(child, tint, result);
    }
}
