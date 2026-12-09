package org.enthusia.tags;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EquippedTagAnimationTest {
    private static final String LINE_FORMAT = "<gray>[{tag}<gray>]";

    @Test
    void animationIsOptInAndRespectsEquippedTagVisibility() {
        TagRegistry registry = new TagRegistry();
        EquippedTagAnimation animation = EquippedTagAnimation.from(
            "<gradient:#ff9933:#fff6cb:#ffcc44:{phase}>Hero</gradient>");
        registry.register(new TagDefinition("hero", "Hero", "<gold>Hero</gold>",
            Material.NAME_TAG, List.of(), "private_reward", animation));
        PlayerTagData data = new PlayerTagData();
        data.getOwnedTags().add("hero");
        data.setSelectedTag("hero");

        var still = CachedTagPlaceholderResolver.resolve(
            data, registry, false, LINE_FORMAT, "Lincoln", value -> value, tag -> true);
        var first = CachedTagPlaceholderResolver.resolve(
            data, registry, false, LINE_FORMAT, "Lincoln", value -> value, tag -> true, 0L);
        var next = CachedTagPlaceholderResolver.resolve(
            data, registry, false, LINE_FORMAT, "Lincoln", value -> value, tag -> true, 1000L);
        assertNotEquals(first.miniMessage(), next.miniMessage());
        assertNotEquals(still.miniMessage(), first.miniMessage());
        assertEquals(still.plain(), first.plain());
        assertEquals(animation.frame(0), animation.frame(4000));
        assertNull(EquippedTagAnimation.from("<gold>Hero</gold>"));
        assertSame(TagPlaceholderOutput.EMPTY, CachedTagPlaceholderResolver.resolve(
            data, registry, false, LINE_FORMAT, "Lincoln", value -> value, tag -> false, 1000L));
        assertSame(TagPlaceholderOutput.EMPTY, CachedTagPlaceholderResolver.resolve(
            data, registry, true, LINE_FORMAT, "Lincoln", value -> value, tag -> true, 1000L));
        registry.register(new TagDefinition("hero", "Hero", "<gold>Hero</gold>", Material.NAME_TAG, List.of()));
        assertEquals(still, CachedTagPlaceholderResolver.resolve(
            data, registry, false, LINE_FORMAT, "Lincoln", value -> value, tag -> true, 1000L));
    }
}
