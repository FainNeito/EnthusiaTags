package org.enthusia.tags.cosmetics;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Set;
import java.util.UUID;
import org.enthusia.tags.*;
import org.enthusia.tags.rewards.RewardService;
import org.junit.jupiter.api.Test;

class FirstLightPresenceTest {
    @Test void installOnlyTheMatchedPairAndPreserveAnExistingDefinition() {
        var choices = new HashMap<String, CosmeticDefinition>();
        FirstLightPresence.install(choices, Set.of("join"));
        assertTrue(choices.isEmpty());
        FirstLightPresence.install(choices, Set.of("join", "quit"));
        assertEquals(2, choices.size());
        var join = choices.get("ny2027_daybreak");
        assertEquals(CosmeticType.JOIN_MESSAGE, join.getType());
        assertEquals(CosmeticType.QUIT_MESSAGE, choices.get("ny2027_afterglow").getType());
        assertTrue(FirstLightPresence.matches(join));
        assertTrue(CosmeticsService.messageExample(join, "Guest").contains("Guest"));
        assertFalse(CosmeticsService.messageExample(join, "Guest").contains("{prefix}"));
        choices.clear();
        var custom = mock(CosmeticDefinition.class);
        choices.put("ny2027_daybreak", custom);
        FirstLightPresence.install(choices, Set.of("join","quit"));
        assertEquals(1, choices.size());
        assertSame(custom, choices.get("ny2027_daybreak"));
        assertFalse(FirstLightPresence.matches(custom));
    }

    @Test void claimedAndPersistedBothRequired() {
        var plugin = mock(EnthusiaTagsPlugin.class);
        var rewards = mock(RewardService.class);
        var tags = mock(TagService.class);
        var registry = new TagRegistry();
        var id = UUID.randomUUID();
        var light = mock(TagDefinition.class);
        var dawn = mock(TagDefinition.class);
        when(light.getId()).thenReturn("first_light_2027");
        when(dawn.getId()).thenReturn("dawn_2027");
        registry.register(light);
        registry.register(dawn);
        when(plugin.getRewardService()).thenReturn(rewards);
        when(plugin.getTagService()).thenReturn(tags);
        when(tags.getRegistry()).thenReturn(registry);
        when(tags.canUseEarnedCosmetic(id, light)).thenReturn(true);
        assertFalse(FirstLightPresence.owns(plugin, id));
        when(rewards.isClaimed(id, "first_light_2027")).thenReturn(true);
        assertFalse(FirstLightPresence.owns(plugin, id));
        when(tags.canUseEarnedCosmetic(id, dawn)).thenReturn(true);
        assertTrue(FirstLightPresence.owns(plugin, id));
    }

    @Test void quitRetainsClaimUntilPresenceRenders() throws Exception {
        var method = org.enthusia.tags.rewards.RewardTracker.class.getMethod(
            "onQuit", org.bukkit.event.player.PlayerQuitEvent.class);
        var delivery = method.getAnnotation(org.bukkit.event.EventHandler.class);
        assertNotNull(delivery);
        assertEquals(org.bukkit.event.EventPriority.MONITOR, delivery.priority());
    }
}
