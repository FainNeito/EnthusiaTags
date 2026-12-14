package org.enthusia.tags.cosmetics;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.enthusia.tags.*;
import org.enthusia.tags.rewards.RewardDefinition;
import org.enthusia.tags.rewards.RewardService;
import org.junit.jupiter.api.Test;

class FirstLightPresenceTest {
    @Test void installEachAvailableStyleAndPreserveAnExistingDefinition() {
        var choices = new HashMap<String, CosmeticDefinition>();
        var warnings = FirstLightPresence.install(choices, Set.of("join"), Set.of());
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("ny2027_afterglow"));
        assertTrue(warnings.getFirst().contains("missing category"));
        assertEquals(Set.of("ny2027_daybreak"), choices.keySet());
        FirstLightPresence.install(choices, Set.of("join", "quit"), Set.of());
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
        FirstLightPresence.install(choices, Set.of("join", "quit"), Set.of());
        assertEquals(2, choices.size());
        assertTrue(FirstLightPresence.matches(choices.get("ny2027_afterglow")));
        assertSame(custom, choices.get("ny2027_daybreak"));
        assertFalse(FirstLightPresence.matches(custom));
    }

    @Test void customQuitDoesNotDisableTheJoinMessage() {
        var choices = new HashMap<String, CosmeticDefinition>();
        var custom = mock(CosmeticDefinition.class);
        choices.put("ny2027_afterglow", custom);
        FirstLightPresence.install(choices, Set.of("join", "quit"), Set.of());
        assertSame(custom, choices.get("ny2027_afterglow"));
        assertTrue(FirstLightPresence.matches(choices.get("ny2027_daybreak")));
    }

    @Test void evenMalformedConfiguredIdsReserveOnlyTheNamedStyle() {
        var choices = new HashMap<String, CosmeticDefinition>();
        var warnings = FirstLightPresence.install(choices, Set.of("join", "quit"), Set.of("NY2027_Daybreak"));
        assertEquals(Set.of("ny2027_afterglow"), choices.keySet());
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("ny2027_daybreak"));
        assertTrue(warnings.getFirst().contains("already in use"));
        assertEquals(List.of("&7Afterglow leave message in /cosmetics"), FirstLightPresence.bonuses(choices));
    }

    @Test void displayedBonusesFollowTheCurrentCatalogAndNeverPromiseCustomStyles() {
        var plugin = mock(EnthusiaTagsPlugin.class);
        var cosmetics = new CosmeticsService(plugin, mock(Messages.class), mock(PerformanceMonitor.class));
        when(plugin.getCosmeticsService()).thenReturn(cosmetics);
        var service = new RewardService(plugin, mock(TagService.class), mock(Messages.class), mock(PerformanceMonitor.class));
        var original = List.of("Custom wording", "&7Includes the Daybreak join and Afterglow leave messages.");
        var reward = new RewardDefinition("FIRST_LIGHT_2027", "Custom", original, null,
            List.of(), List.of(), "new_year_2027");
        var other = new RewardDefinition("other", "Other", original, null, List.of(), List.of(), "other");
        assertEquals(original, service.displayDescription(other));
        assertEquals(List.of("Custom wording"), service.displayDescription(reward));
        var choices = cosmetics.getCosmetics();
        assertTrue(FirstLightPresence.install(choices, Set.of("join", "quit"), Set.of()).isEmpty());
        String join = "&7Daybreak join message in /cosmetics";
        String quit = "&7Afterglow leave message in /cosmetics";
        assertEquals(List.of("Custom wording", join, quit), service.displayDescription(reward));
        choices.put("ny2027_afterglow", mock(CosmeticDefinition.class));
        assertEquals(List.of("Custom wording", join), service.displayDescription(reward));
        choices.clear();
        FirstLightPresence.install(choices, Set.of("quit"), Set.of());
        assertEquals(List.of("Custom wording", quit), service.displayDescription(reward));
        choices.put("ny2027_afterglow", mock(CosmeticDefinition.class));
        assertEquals(List.of("Custom wording"), service.displayDescription(reward));
        assertEquals(original, reward.getDescription());
    }

    @Test void sourceGuidanceRequiresAVisibleValidCard() {
        var rewards = mock(RewardService.class);
        var card = new RewardDefinition("first_light_2027", "Custom event", List.of(), null,
            List.of(), List.of(), "new_year_2027");
        var unavailable = List.of("&7No public claim currently available.");
        assertEquals(unavailable, FirstLightPresence.source(null));
        when(rewards.getRewards()).thenReturn(Map.of("first_light_2027", card));
        assertEquals(unavailable, FirstLightPresence.source(rewards));
        when(rewards.isAvailable()).thenReturn(true);
        var shown = FirstLightPresence.source(rewards);
        assertTrue(shown.getFirst().contains("Custom event"));
        assertTrue(shown.getLast().contains("Holidays > New Year 2027"));
        when(rewards.getRewards()).thenReturn(Map.of("first_light_2027", card.withHiddenUntilEarned(true)));
        assertEquals(unavailable, FirstLightPresence.source(rewards));
        when(rewards.getRewards()).thenReturn(Map.of());
        assertEquals(unavailable, FirstLightPresence.source(rewards));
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
