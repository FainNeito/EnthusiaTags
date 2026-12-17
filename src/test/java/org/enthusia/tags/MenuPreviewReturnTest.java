package org.enthusia.tags;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MenuPreviewReturnTest {
    private final EnthusiaTagsPlugin plugin = mock(EnthusiaTagsPlugin.class);
    // InventoryType needs a live server registry. Exercise that check in the loopback server scenario.
    private boolean personal;
    private final MenuPreviewReturn returns = new MenuPreviewReturn(plugin, p -> personal);
    private final Player player = mock(Player.class);
    private final ItemStack cursor = mock(ItemStack.class);
    private final Server server = mock(Server.class);
    private final BukkitScheduler scheduler = mock(BukkitScheduler.class);
    private final Runnable reopen = mock(Runnable.class);
    private final List<Runnable> scheduled = new ArrayList<>();

    @BeforeEach void setup() {
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.isOnline()).thenReturn(true);
        when(player.getItemOnCursor()).thenReturn(cursor);
        when(cursor.isEmpty()).thenReturn(true);
        when(plugin.getServer()).thenReturn(server);
        when(plugin.isEnabled()).thenReturn(true);
        when(server.getPlayer(player.getUniqueId())).thenReturn(player);
        when(server.getScheduler()).thenReturn(scheduler);
        when(scheduler.runTaskLater(eq(plugin), any(Runnable.class), eq(40L))).thenAnswer(invocation -> {
            scheduled.add(invocation.getArgument(1));
            return null;
        });
    }

    private void play(Runnable resume) {
        personal = false;
        returns.play(player, 40, () -> {
            assertTrue(PrivatePreview.isClosing(player));
            personal = true;
        }, resume);
        assertFalse(PrivatePreview.isClosing(player));
    }

    @Test void onlyLatestPreviewReturnsOnceOutsideTheClickAndWithoutQueueRetries() {
        play(reopen);
        var seen = new ArrayList<Boolean>();
        play(() -> seen.add(PrivatePreview.isClosing(player)));
        assertTrue(seen.isEmpty());
        scheduled.forEach(Runnable::run);
        scheduled.forEach(Runnable::run);
        assertEquals(List.of(true), seen);
        assertFalse(PrivatePreview.isClosing(player));
        verifyNoInteractions(reopen);
    }

    @Test void evenBriefNavigationAndCommandsCancelTheReturn() {
        play(reopen);
        var opened = mock(InventoryOpenEvent.class);
        when(opened.getPlayer()).thenReturn(player);
        returns.opened(opened);
        scheduled.removeFirst().run();
        play(reopen);
        var command = mock(PlayerCommandPreprocessEvent.class);
        when(command.getPlayer()).thenReturn(player);
        returns.command(command);
        scheduled.removeFirst().run();
        verifyNoInteractions(reopen);
    }

    @Test void quitReloadSessionReplacementAndBusyCursorCannotReopen() {
        play(reopen);
        var quit = mock(PlayerQuitEvent.class);
        when(quit.getPlayer()).thenReturn(player);
        returns.quit(quit);
        scheduled.removeFirst().run();
        play(reopen);
        returns.clear();
        scheduled.removeFirst().run();
        play(reopen);
        when(cursor.isEmpty()).thenReturn(false);
        scheduled.removeFirst().run();
        when(cursor.isEmpty()).thenReturn(true);
        play(reopen);
        personal = false;
        scheduled.removeFirst().run();
        play(reopen);
        when(server.getPlayer(player.getUniqueId())).thenReturn(mock(Player.class));
        scheduled.removeFirst().run();
        verifyNoInteractions(reopen);
    }

    @Test void refusedSampleDoesNotQueueAnything() {
        personal = false;
        returns.play(player, 40, () -> {}, reopen);
        verifyNoInteractions(scheduler, reopen);
    }
}
