package org.enthusia.tags.cosmetics;

import java.util.UUID;
import org.bukkit.entity.Player;
import org.enthusia.tags.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BugHunterOwnershipTest {
    @Test void onlyPersistedExterminatorOwnersInheritTheMatchingTrail() {
        var plugin = mock(EnthusiaTagsPlugin.class);
        var tags = mock(TagService.class);
        var registry = new TagRegistry();
        when(plugin.getTagService()).thenReturn(tags);
        when(tags.getRegistry()).thenReturn(registry);
        var service = new CosmeticsService(plugin, mock(Messages.class), mock(PerformanceMonitor.class),
            mock(CosmeticsStorage.class));
        var player = mock(Player.class);
        var id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        var tag = mock(TagDefinition.class);
        when(tag.getId()).thenReturn("exterminator");
        registry.register(tag);
        var trail = mock(CosmeticDefinition.class);
        when(trail.getId()).thenReturn("trail_bug_hunter");
        when(trail.getPermission()).thenReturn("enthusiatags.entitlement.bug_hunter");
        service.getCosmetics().put(trail.getId(), trail);
        assertFalse(service.canUse(player, trail));
        when(tags.canUseEarnedCosmetic(id, tag)).thenReturn(true);
        assertTrue(service.canUse(player, trail));
        when(player.isPermissionSet(trail.getPermission())).thenReturn(true);
        assertFalse(service.canUse(player, trail));
        when(trail.getPermission()).thenReturn("other.permission");
        assertFalse(service.canUse(player, trail));
        when(player.hasPermission("other.permission")).thenReturn(true);
        assertTrue(service.canUse(player, trail));
    }
}
