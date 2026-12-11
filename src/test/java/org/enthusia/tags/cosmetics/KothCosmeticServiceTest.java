package org.enthusia.tags.cosmetics;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.enthusia.tags.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KothCosmeticServiceTest {
    @Test void wildcardDoesNotGrantBundlesAndEquippedEffectsAreRechecked() {
        EnthusiaTagsPlugin plugin = mock(EnthusiaTagsPlugin.class);
        TagService tags = mock(TagService.class);
        TagRegistry registry = new TagRegistry();
        when(tags.getRegistry()).thenReturn(registry);
        when(plugin.getTagService()).thenReturn(tags);
        var config = new YamlConfiguration();
        when(plugin.getConfig()).thenReturn(config);
        CosmeticsStorage storage = mock(CosmeticsStorage.class);
        when(storage.setSelectionAsync(any(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));
        var service = new CosmeticsService(plugin, mock(Messages.class), mock(PerformanceMonitor.class), storage);
        for (String category : List.of("kill", "death", "join", "kill_message")) {
            service.getCategories().put(category, new CosmeticsCategory(category, category, Material.PAPER));
        }
        service.loadKothCollection();
        assertTrue(service.getCosmetics().isEmpty());
        config.set("koth-collection.enabled", true);
        service.loadKothCollection();
        Player player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn("Summit");
        when(player.hasPermission(anyString())).thenReturn(true);
        var call = service.getCosmetics().get("koth_summit_call");
        assertEquals("First Ascent", service.requiredTitle(call));
        assertFalse(service.canUse(player, call));
        assertFalse(service.toggleCosmetic(player,call));
        assertFalse(service.setSelection(player, "join", call.getId()));
        verifyNoInteractions(storage);
        TagDefinition ascent = registry.get("koth_first_ascent");
        when(tags.canUseEarnedCosmetic(id, ascent)).thenReturn(true);
        assertTrue(service.hasKothBundle("koth_first_ascent"));
        assertFalse(service.hasKothBundle("koth_sovereign_crown"));
        assertFalse(service.canUse(player, call)); // live visibility has not been confirmed
        when(tags.canShowCosmetic(player)).thenReturn(true);
        assertTrue(service.canUse(player, call));
        assertFalse(service.canUse(player, service.getCosmetics().get("koth_black_banner")));
        assertFalse(service.setSelection(player, "kill", call.getId()));
        assertTrue(service.toggleCosmetic(player, call));
        assertTrue(service.getJoinMessage(player).contains("Summit"));
        assertNull(service.getActiveSelection(UUID.randomUUID(), "join", player));
        when(tags.canUseEarnedCosmetic(id, ascent)).thenReturn(false);
        assertNull(service.getJoinMessage(player));
        assertNull(service.getActiveSelection(id, "join", player));
        assertTrue(service.toggleCosmetic(player, call));
        assertNull(service.getSelection(id, "join"));
    }
}
