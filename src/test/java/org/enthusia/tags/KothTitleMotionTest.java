package org.enthusia.tags;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KothTitleMotionTest {
    @Test void motionIsQuietSeamlessAndConfinedToVisibleEquippedTitles() {
        for (boolean fonts : List.of(false, true)) {
            TagRegistry registry = new TagRegistry();
            assertTrue(KothCollection.install(registry, Set.of("kill", "death", "join", "quit", "kill_message"),
                new HashMap<>(), new HashMap<>(), fonts));
            for (TagDefinition tag : registry.getAll()) {
                // The Crown title trembles through its colours in the client's pack, not through frames.
                if (tag.getId().equals("koth_crown_of_sorrow")) assertNull(tag.animation());
                else checkTitle(registry, tag, fonts);
            }
        }
    }

    private void checkTitle(TagRegistry registry, TagDefinition tag, boolean fonts) {
        PlayerTagData data = new PlayerTagData();
        data.getOwnedTags().add(tag.getId());
        data.setSelectedTag(tag.getId());
        TagPlaceholderOutput still = render(registry, data, null, false);
        String flank = switch (tag.getId()) {
            case "koth_first_ascent" -> "";
            case "koth_contender" -> "\u2620";
            case "koth_veteran" -> "\u2620\u2620";
            default -> throw new AssertionError(tag.getId());
        };
        assertEquals(2L * flank.length(), still.plain().chars().filter(c -> c == '\u2620').count());
        if (!flank.isEmpty()) {
            assertTrue(still.plain().contains(flank + " "));
            assertTrue(still.plain().contains(" " + flank));
        }
        assertFalse(still.miniMessage().contains("shadow"));
        Set<String> rendered = new HashSet<>();
        List<Integer> previous = null;
        for (int frame = 0; frame <= 120; frame++) {
            TagPlaceholderOutput output = render(registry, data, 100L * frame, false);
            assertEquals(still.plain(), output.plain());
            assertEquals(still.id(), output.id());
            assertEquals(fonts, output.miniMessage().contains("enthusia:koth/"));
            assertFalse(output.miniMessage().contains("shadow"));
            assertFalse(output.miniMessage().contains("{phase}"));
            assertFalse(output.miniMessage().contains("obfuscated"));
            rendered.add(output.miniMessage());
            if (!flank.isEmpty()) {
                String tint = flank.length() == 1 ? "#ffc681" : "#f1ab99";
                String crest = "<font:minecraft:default><" + tint + ">" + flank + "</" + tint + "></font>";
                String template = tag.animation().frame(100L * frame);
                assertTrue(template.startsWith(crest + " <gradient:"));
                assertTrue(template.endsWith("</gradient> " + crest));
                assertTrue(tag.getTagText().startsWith(crest + " <gradient:"));
                assertTrue(tag.getTagText().endsWith("</gradient> " + crest));
            }
            List<Integer> sample = new ArrayList<>();
            channels(TagTextFormat.deserializeCompat(output.miniMessage()), null, sample);
            assertFalse(sample.isEmpty());
            if (previous != null) {
                assertEquals(previous.size(), sample.size());
                for (int i = 0; i < sample.size(); i++) {
                    assertTrue(Math.abs(previous.get(i) - sample.get(i)) <= 3, "gradient jumped");
                }
            }
            previous = sample;
        }
        assertTrue(rendered.size() >= 25, "the actual equipped MiniMessage output must move");
        assertEquals(render(registry, data, 0L, false), render(registry, data, 12000L, false));
        assertEquals(render(registry, data, -100L, false), render(registry, data, 11900L, false));
        assertEquals(still, render(registry, data, null, false));
        assertSame(TagPlaceholderOutput.EMPTY, render(registry, data, 250L, true));
        data.setVanished(true);
        assertSame(TagPlaceholderOutput.EMPTY, render(registry, data, 250L, false));
    }

    private TagPlaceholderOutput render(TagRegistry registry, PlayerTagData data, Long time, boolean hidden) {
        return CachedTagPlaceholderResolver.resolve(data, registry, hidden, "<gray>[{tag}<gray>]",
            "Fixture", value -> value, tag -> true, time);
    }

    private void channels(Component component, TextColor parent, List<Integer> values) {
        TextColor color = component.color() == null ? parent : component.color();
        if (component instanceof TextComponent text && color != null) {
            for (int i = 0; i < text.content().length(); i++) {
                values.add(color.red());
                values.add(color.green());
                values.add(color.blue());
            }
        }
        for (Component child : component.children()) channels(child, color, values);
    }
}
