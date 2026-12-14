package org.enthusia.tags.rewards;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

class FirstLight2027Test {
    @Test void noMissingDisabledOrImpersonatedSource() {
        Plugin live = mock(Plugin.class);
        Plugin impostor = mock(Plugin.class);
        PluginManager plugins = mock(PluginManager.class);
        when(plugins.getPlugin("EnthusiaHolidays")).thenReturn(live);
        when(impostor.isEnabled()).thenReturn(true);
        assertFalse(FirstLight2027.owner(null, plugins));
        assertFalse(FirstLight2027.owner(impostor, plugins));
        assertFalse(FirstLight2027.owner(live, plugins));
        when(live.isEnabled()).thenReturn(true);
        assertTrue(FirstLight2027.owner(live, plugins));
        assertFalse(FirstLight2027.COUNTER.matches("[a-z0-9_]{1,64}"));
    }

    @Test void invalidCriteriaAndSubstitutedPayoutsFailClosed() {
        var criterion = mock(RewardCriterion.class);
        when(criterion.isValid()).thenReturn(true);
        when(criterion.getType()).thenReturn(RewardCriterionType.CUSTOM_COUNTER);
        when(criterion.getSourceType()).thenReturn(RewardSourceType.CUSTOM_COUNTER);
        when(criterion.getAmount()).thenReturn(1L);
        when(criterion.getKey()).thenReturn(FirstLight2027.COUNTER);
        var rules = List.of(criterion);
        var light = new RewardAction(RewardActionType.TAG, "first_light_2027", 1, "");
        var dawn = new RewardAction(RewardActionType.TAG, "dawn_2027", 1, "");
        var money = new RewardAction(RewardActionType.MONEY, "dawn_2027", 1, "");
        assertTrue(FirstLight2027.valid(rules, List.of(light, dawn)));
        assertFalse(FirstLight2027.valid(rules, List.of(light)));
        assertFalse(FirstLight2027.valid(rules, List.of(light, light)));
        assertFalse(FirstLight2027.valid(rules, List.of(light, money)));
        assertFalse(FirstLight2027.valid(List.of(), List.of(light, dawn)));
        when(criterion.getKey()).thenReturn("watcher_theme_heard");
        assertFalse(FirstLight2027.valid(rules, List.of(light, dawn)));
    }
}
