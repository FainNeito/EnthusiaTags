package org.enthusia.tags.daily;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DailyReminderTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 8);
    private static final String PERMISSION = "enthusia.tags.daily";
    private static final String ENABLED = "daily.discovery.enabled";
    private static final ZoneId ZONE = ZoneId.of("America/Indiana/Indianapolis");
    private static final Optional<DailyReminder.Offer> OFFER = Optional.of(new DailyReminder.Offer(TODAY, 5));

    @Test
    void offByDefaultAndNeverSchedulesForDeniedOrUnavailablePlayers() {
        var f = new Fixture();
        f.reminder.join(f.player);
        f.reminder.claimed(f.player, TODAY, ZONE);
        f.enable();
        when(f.player.hasPermission(PERMISSION)).thenReturn(false);
        f.reminder.join(f.player);
        when(f.player.hasPermission(PERMISSION)).thenReturn(true);
        f.ready = false;
        f.reminder.join(f.player);
        verifyNoInteractions(f.scheduler);
        verify(f.player, never()).sendMessage(any(Component.class));
    }

    @Test
    void oneClickableOfferEvenIfJoinTaskAndCompletionAreRepeated() {
        var f = new Fixture();
        f.enable();
        f.reminder.join(f.player);
        f.reminder.join(f.player);
        verify(f.scheduler).runTaskLater(eq(f.plugin), any(Runnable.class), eq(2400L));
        f.delays.getFirst().run();
        f.delays.getFirst().run();
        assertEquals(1, f.answers.size());
        f.answers.getFirst().complete(OFFER);
        verify(f.player, never()).sendMessage(any(Component.class));
        f.callbacks.getFirst().run();
        f.callbacks.getFirst().run();
        f.reminder.join(f.player);
        assertEquals(1, f.delays.size());
        var message = ArgumentCaptor.forClass(Component.class);
        verify(f.player).sendMessage(message.capture());
        assertEquals(ClickEvent.runCommand("/daily"), message.getValue().clickEvent());
        assertEquals("Today's daily reward: 5 Raw Gold. Use /daily to open the reward menu.",
            PlainTextComponentSerializer.plainText().serialize(message.getValue()));
        assertEquals(TextColor.color(0xFFF6E0), message.getValue().color());
        assertAccent(message.getValue(), "5 Raw Gold", 0xFFCF1F);
        assertAccent(message.getValue(), "/daily", 0xFFCF1F);
    }

    @Test
    void returningDelayIsSeparateAndCustomDelaysAreClamped() {
        var f = new Fixture();
        f.enable();
        when(f.player.hasPlayedBefore()).thenReturn(true);
        f.reminder.join(f.player);
        verify(f.scheduler).runTaskLater(eq(f.plugin), any(Runnable.class), eq(400L));
        f.reminder.quit(f.player);
        verify(f.task).cancel();
        f.config.set("daily.discovery.returning-delay-seconds", 0L);
        f.reminder.join(f.player);
        verify(f.scheduler).runTaskLater(eq(f.plugin), any(Runnable.class), eq(20L));
        f.reminder.quit(f.player);
        when(f.player.hasPlayedBefore()).thenReturn(false);
        f.config.set("daily.discovery.new-player-delay-seconds", Long.MAX_VALUE);
        f.reminder.join(f.player);
        verify(f.scheduler).runTaskLater(eq(f.plugin), any(Runnable.class), eq(72000L));
    }

    @Test
    void maintenanceSuppressesAtJoinReadAndDelivery() {
        try (var policy = mockStatic(DailyMaintenancePolicy.class)) {
            for (int phase = 0; phase < 3; phase++) {
                var f = new Fixture();
                f.enable();
                policy.when(DailyMaintenancePolicy::claimsPaused).thenReturn(phase == 0);
                f.reminder.join(f.player);
                if (phase == 0) assertTrue(f.delays.isEmpty());
                policy.when(DailyMaintenancePolicy::claimsPaused).thenReturn(phase == 1);
                f.delays.forEach(Runnable::run);
                if (phase < 2) assertTrue(f.answers.isEmpty());
                f.answers.forEach(answer -> answer.complete(OFFER));
                policy.when(DailyMaintenancePolicy::claimsPaused).thenReturn(true);
                f.callbacks.forEach(Runnable::run);
                verify(f.player, never()).sendMessage(any(Component.class));
            }
        }
    }

    @Test
    void suppressesStaleOrUnavailableCompletions() {
        for (String cause : List.of("midnight", "permission", "offline", "not ready", "disabled",
                                    "opened or claiming", "quit", "reload", "read failed", "ineligible")) {
            var f = new Fixture();
            f.start();
            var answer = f.answers.getFirst();
            switch (cause) {
                case "midnight" -> f.date = TODAY.plusDays(1);
                case "permission" -> when(f.player.hasPermission(PERMISSION)).thenReturn(false);
                case "offline" -> when(f.player.isOnline()).thenReturn(false);
                case "not ready" -> f.ready = false;
                case "disabled" -> f.config.set(ENABLED, false);
                case "opened or claiming" -> f.reminder.dismiss(f.player);
                case "quit" -> f.reminder.quit(f.player);
                case "reload" -> f.reminder.clear();
                case "read failed" -> answer.completeExceptionally(new IllegalStateException("test"));
                case "ineligible" -> answer.complete(Optional.empty());
                default -> fail(cause);
            }
            answer.complete(OFFER);
            f.callbacks.forEach(Runnable::run);
            verify(f.player, never()).sendMessage(any(Component.class));
        }
    }

    @Test
    void rejoiningWithTheSameUuidDoesNotInheritStaleCallbacksOrQuit() {
        var f = new Fixture();
        f.start();
        var next = f.onlinePlayer(f.player.getUniqueId());
        f.reminder.join(next);
        f.reminder.quit(f.player);
        f.delays.get(1).run();
        f.answers.forEach(answer -> answer.complete(OFFER));
        f.callbacks.forEach(Runnable::run);
        verify(f.player, never()).sendMessage(any(Component.class));
        verify(next).sendMessage(any(Component.class));
    }

    @Test
    void resetUsesLocalCalendarEvenOnDstAndNeverSkipsTomorrowOnLateCompletion() {
        var f = new Fixture();
        f.enable();
        f.reminder.claimed(f.player, TODAY, ZONE);
        f.date = TODAY.plusDays(1);
        f.reminder.claimed(f.player, TODAY, ZONE);
        var message = ArgumentCaptor.forClass(Component.class);
        verify(f.player).sendMessage(message.capture());
        String localReset = "2026-03-09 00:00 (America/Indiana/Indianapolis)";
        assertEquals("Your next daily reward resets at " + localReset + ". Use /daily after the reset.",
            PlainTextComponentSerializer.plainText().serialize(message.getValue()));
        assertNull(message.getValue().clickEvent(), "Reset is not a second command action");
        assertAccent(message.getValue(), localReset, 0xF2D887);
        assertAccent(message.getValue(), "/daily", 0xFFCF1F);
    }

    @Test
    void previewRespectsAllOwnersAndNeverReserves() throws Exception {
        var storage = mock(DailyIpStorage.class);
        UUID id = UUID.randomUUID(), sibling = UUID.randomUUID(), other = UUID.randomUUID();
        String address = "synthetic-only";
        when(storage.owners(TODAY, address)).thenReturn(
            Set.of(), Set.of(id), Set.of(sibling), Set.of(sibling, other));
        when(storage.siblingGroup(id)).thenReturn(Set.of(id, sibling));
        assertTrue(DailyService.canOffer(storage, id, TODAY, address));
        assertTrue(DailyService.canOffer(storage, id, TODAY, address));
        assertTrue(DailyService.canOffer(storage, id, TODAY, address));
        assertFalse(DailyService.canOffer(storage, id, TODAY, address));
        verify(storage, times(4)).owners(TODAY, address);
        verify(storage, times(2)).siblingGroup(id);
        verifyNoMoreInteractions(storage);
    }

    private static final class Fixture {
        final JavaPlugin plugin = mock(JavaPlugin.class);
        final BukkitScheduler scheduler = mock(BukkitScheduler.class);
        final BukkitTask task = mock(BukkitTask.class);
        final Player player = onlinePlayer(UUID.randomUUID());
        final YamlConfiguration config = new YamlConfiguration();
        final List<CompletableFuture<Optional<DailyReminder.Offer>>> answers = new ArrayList<>();
        final List<Runnable> delays = new ArrayList<>();
        final List<Runnable> callbacks = new ArrayList<>();
        final DailyReminder reminder;
        LocalDate date = TODAY;
        boolean ready = true;

        Fixture() {
            var server = mock(Server.class);
            when(plugin.getServer()).thenReturn(server);
            when(server.getScheduler()).thenReturn(scheduler);
            when(plugin.getConfig()).thenReturn(config);
            when(scheduler.runTaskLater(eq(plugin), any(Runnable.class), anyLong())).thenAnswer(call -> {
                delays.add(call.getArgument(1));
                return task;
            });
            reminder = new DailyReminder(plugin, ignored -> {
                var answer = new CompletableFuture<Optional<DailyReminder.Offer>>();
                answers.add(answer);
                return answer;
            }, ignored -> ready, () -> date, callbacks::add, amount -> (int) amount + " Raw Gold");
        }

        Player onlinePlayer(UUID id) {
            var result = mock(Player.class);
            when(result.getUniqueId()).thenReturn(id);
            when(result.isOnline()).thenReturn(true);
            when(result.hasPermission(PERMISSION)).thenReturn(true);
            return result;
        }

        void enable() { config.set(ENABLED, true); }

        void start() {
            enable();
            reminder.join(player);
            delays.getFirst().run();
        }
    }

    @Test void menuRetainsTitleWithoutChangingWeight() {
        assertEquals("Daily Rewards", PlainTextComponentSerializer.plainText().serialize(DailyMenuRenderer.TITLE));
        assertEquals(TextColor.color(0x962019), DailyMenuRenderer.TITLE.color(),
            "Gold is for dark overlays; the light chest title needs a darker color");
        assertEquals(net.kyori.adventure.text.format.TextDecoration.State.NOT_SET,
            DailyMenuRenderer.TITLE.decoration(net.kyori.adventure.text.format.TextDecoration.BOLD));
    }

    private static void assertAccent(Component line, String expected, int rgb) {
        assertTrue(line.children().stream().anyMatch(c -> c instanceof TextComponent part
            && expected.equals(part.content()) && TextColor.color(rgb).equals(c.color())), expected);
    }
}
