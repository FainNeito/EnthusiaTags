package org.enthusia.tags;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.enthusia.tags.rewards.RewardService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrivateTagSampleTest {
    private final EnthusiaTagsPlugin plugin = mock(EnthusiaTagsPlugin.class);
    private final TagService tags = new TagService(plugin, mock(Messages.class), mock(PerformanceMonitor.class));
    private final RewardService rewards = mock(RewardService.class);
    private final Player player = mock(Player.class);

    private TagDefinition setup(String id, String gate) {
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("Winter");
        when(player.isOnline()).thenReturn(true);
        when(player.hasPermission("enthusia.tags.use")).thenReturn(true);
        when(plugin.getRewardService()).thenReturn(rewards);
        when(rewards.isAvailable()).thenReturn(true);
        var tag = new TagDefinition(id, id, "&6Dawn {player}", Material.PAPER, List.of(), gate);
        tags.getRegistry().register(tag);
        return tag;
    }

    @Test void registeredLockedTagsUseRealRendererWithoutOwnershipOrSelection() {
        var first = setup("locked", null);
        var second = new TagDefinition("second", "Lunar", "<gold>Lunar</gold>", Material.PAPER, List.of());
        tags.getRegistry().register(second);
        tags.previewTags(player, List.of(first, second));
        var sample = ArgumentCaptor.forClass(Component.class);
        verify(player).sendActionBar(sample.capture());
        assertEquals("[Dawn Winter] [Lunar] Winter",
            PlainTextComponentSerializer.plainText().serialize(sample.getValue()));
        verify(player, never()).sendMessage(any(Component.class));
        assertEquals("", tags.getPlaceholderOutput(player.getUniqueId(), player).miniMessage());
        verify(player, never()).performCommand(anyString());
    }

    @Test void kothSendsOnePrivateChatCopyOfTheRenderedFrame() {
        var tag = setup("koth_contender", null);
        tags.previewTags(player, List.of(tag));
        var sample = ArgumentCaptor.forClass(Component.class);
        verify(player).sendActionBar(sample.capture());
        verify(player).sendMessage(sample.getValue());
        assertEquals("[Dawn Winter] Winter",
            PlainTextComponentSerializer.plainText().serialize(sample.getValue()));
        assertEquals("", tags.getPlaceholderOutput(player.getUniqueId(), player).miniMessage());
        verify(player, never()).performCommand(anyString());
    }

    @Test void replacedDefinitionsRevokedPermissionsAndHiddenEvidenceAreRechecked() {
        var hidden = setup("remembered", "last_watch_remembered_2026");
        tags.previewTags(player, List.of(hidden));
        when(rewards.canRevealTag(player, hidden)).thenReturn(true);
        assertTrue(tags.canSample(player, hidden));
        when(player.hasPermission("enthusia.tags.use")).thenReturn(false);
        tags.previewTags(player, List.of(hidden));
        when(player.hasPermission("enthusia.tags.use")).thenReturn(true);
        tags.getRegistry().unregister(hidden.getId());
        tags.previewTags(player, List.of(hidden));
        var early = setup("first_crowned", null);
        tags.previewTags(player, List.of(early));
        var another = setup("another", null);
        when(rewards.blocksSample(player, another)).thenReturn(true);
        tags.previewTags(player, List.of(another));
        verify(player, never()).closeInventory();
        verify(player, never()).sendMessage(any(Component.class));
        verify(player, never()).sendActionBar(any(Component.class));
    }

    @Test void boundedTimerStopsOnReplacementAndDisconnect() {
        setup("public", null);
        var server = mock(Server.class);
        var scheduler = mock(BukkitScheduler.class);
        var timer = mock(BukkitTask.class);
        var callbacks = new ArrayList<Runnable>();
        when(plugin.getServer()).thenReturn(server);
        when(plugin.isEnabled()).thenReturn(true);
        when(server.getPlayer(player.getUniqueId())).thenReturn(player);
        when(server.getScheduler()).thenReturn(scheduler);
        when(scheduler.runTaskTimer(eq(plugin),any(Runnable.class),eq(1L),eq(2L))).thenAnswer(call -> {
            callbacks.add(call.getArgument(1)); return timer;
        });
        var samples = new PrivatePreview();
        var emitted = new ArrayList<Integer>();
        samples.play(plugin, player, 2, emitted::add);
        callbacks.getFirst().run();
        callbacks.removeFirst().run();
        verify(timer).cancel();
        samples.play(plugin, player, 16, emitted::add);
        samples.play(plugin, player, 16, emitted::add);
        verify(timer, times(2)).cancel();
        when(player.isOnline()).thenReturn(false);
        callbacks.getLast().run();
        verify(timer, times(3)).cancel();
        assertEquals(List.of(0,1), emitted);
    }
}
