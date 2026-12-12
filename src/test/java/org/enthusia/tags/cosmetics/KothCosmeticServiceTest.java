package org.enthusia.tags.cosmetics;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.enthusia.tags.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KothCosmeticServiceTest {
    @Test void veteranKillLineRequiresItsOwnTitleAndNeverChangesAnExistingChoiceOrMutedDeath() {
        EnthusiaTagsPlugin plugin = mock(EnthusiaTagsPlugin.class);
        when(plugin.getName()).thenReturn("EnthusiaTags");
        when(plugin.namespace()).thenReturn("enthusiatags");
        TagService tags = mock(TagService.class);
        TagRegistry registry = new TagRegistry();
        when(tags.getRegistry()).thenReturn(registry);
        when(tags.getPlugin()).thenReturn(plugin);
        when(plugin.getTagService()).thenReturn(tags);
        var config = new YamlConfiguration();
        config.set("koth-collection.enabled", true);
        when(plugin.getConfig()).thenReturn(config);
        CosmeticsStorage storage = mock(CosmeticsStorage.class);
        when(storage.setSelectionAsync(any(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));
        var service = new CosmeticsService(plugin, mock(Messages.class), mock(PerformanceMonitor.class), storage);
        for (String category : List.of("kill", "death", "join", "quit", "kill_message")) {
            service.getCategories().put(category, new CosmeticsCategory(category, category, Material.PAPER));
        }
        service.loadKothCollection();
        Player killer = mock(Player.class);
        Player victim = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(killer.getUniqueId()).thenReturn(id);
        when(victim.getUniqueId()).thenReturn(UUID.randomUUID());
        when(killer.getName()).thenReturn("Winter");
        when(victim.getName()).thenReturn("Thaw");
        when(victim.getKiller()).thenReturn(killer);
        when(killer.hasPermission(anyString())).thenReturn(true);
        when(tags.canShowCosmetic(any(Player.class))).thenReturn(true);
        var ordinary = service.getCosmetics().get("koth_standard_breaker");
        var veteran = service.getCosmetics().get("koth_beneath_the_ice");
        assertEquals("Warzone Veteran", service.requiredTitle(veteran));
        when(tags.canUseEarnedCosmetic(id, registry.get("koth_contender"))).thenReturn(true);
        assertTrue(service.toggleCosmetic(killer, ordinary));
        assertFalse(service.toggleCosmetic(killer, veteran));
        TagDefinition veteranTag = registry.get("koth_veteran");
        when(tags.canUseEarnedCosmetic(id, veteranTag)).thenReturn(true);
        assertEquals("&6Winter &7broke &6Thaw&7's standard.", service.getKillMessage(killer,victim));
        assertTrue(service.toggleCosmetic(killer, veteran));
        assertEquals("&bWinter &7sent &bThaw &7beneath the ice.", service.getKillMessage(killer,victim));
        var listener = new CosmeticsListener(service, tags, null, null);
        PlayerDeathEvent death = mock(PlayerDeathEvent.class);
        when(death.getEntity()).thenReturn(victim);
        listener.onDeath(death);
        verify(death,never()).deathMessage(any(Component.class));
        when(death.deathMessage()).thenReturn(Component.text("original"));
        listener.onDeath(death);
        verify(death).deathMessage(argThat(line -> "Winter sent Thaw beneath the ice.".equals(
            PlainTextComponentSerializer.plainText().serialize(line))));
        when(tags.canShowCosmetic(victim)).thenReturn(false);
        assertNull(service.getKillMessage(killer,victim));
        when(tags.canShowCosmetic(victim)).thenReturn(true);
        when(tags.canUseEarnedCosmetic(id, veteranTag)).thenReturn(false);
        assertNull(service.getKillMessage(killer,victim));
        assertTrue(service.toggleCosmetic(killer, ordinary));
        assertTrue(service.getKillMessage(killer,victim).contains("standard"));
    }

    @Test void previewUsesTheRuntimeKillTemplate() throws Exception {
        var config = new YamlConfiguration();
        config.load(new java.io.InputStreamReader(getClass().getResourceAsStream("/cosmetics.yml"), java.nio.charset.StandardCharsets.UTF_8));
        var definitions = config.getConfigurationSection("cosmetics");
        var messages = definitions.getKeys(false).stream()
            .filter(id -> "KILL_MESSAGE".equals(definitions.getString(id + ".type"))).toList();
        assertTrue(messages.contains("km_invoice"));
        for (String id : messages) {
            String template = definitions.getString(id + ".message");
            var cosmetic = new CosmeticDefinition(id, id, "kill_message", CosmeticType.KILL_MESSAGE,
                Material.PAPER, null, null, null, template, null, 0, 0, 0, 0);
            assertEquals(template.replace("{killer}", "Winter").replace("{victim}", "Alex") + " &7using &f[Sword]",
                CosmeticsService.messageExample(cosmetic, "Winter"), id);
        }
    }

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
        for (String category : List.of("kill", "death", "join", "quit", "kill_message")) {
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
        assertEquals("+ Summit has returned from the summit.", plain(service.getJoinMessage(player)));
        assertTrue(service.getRoseChatPresenceMessage(player, "join").contains("{prefix}{player}"));
        assertNull(service.getQuitMessage(player)); // Equipping the join does not touch the leave selection.
        var farewell = service.getCosmetics().get("koth_frostline_farewell");
        assertEquals("First Ascent", service.requiredTitle(farewell));
        assertTrue(service.toggleCosmetic(player, farewell));
        assertEquals("- Summit has departed beyond the frostline.", plain(service.getQuitMessage(player)));
        assertTrue(service.getRoseChatPresenceMessage(player, "quit").contains("{prefix}{player}"));
        assertNull(service.getActiveSelection(UUID.randomUUID(), "join", player));
        when(tags.canUseEarnedCosmetic(id, ascent)).thenReturn(false);
        assertNull(service.getJoinMessage(player));
        assertNull(service.getQuitMessage(player));
        assertNull(service.getRoseChatPresenceMessage(player, "quit"));
        assertNull(service.getActiveSelection(id, "join", player));
        assertTrue(service.toggleCosmetic(player, call));
        assertNull(service.getSelection(id, "join"));
    }

    private static String plain(String legacy) {
        return PlainTextComponentSerializer.plainText().serialize(
            net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand().deserialize(legacy));
    }
}
