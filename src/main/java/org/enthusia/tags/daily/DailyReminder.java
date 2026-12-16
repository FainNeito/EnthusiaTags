package org.enthusia.tags.daily;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.enthusia.tags.RetentionPalette;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/** Main-thread presentation only. The worker returns an immutable, advisory snapshot. */
final class DailyReminder {
    private static final String ENABLED = "daily.discovery.enabled";
    private final JavaPlugin plugin;
    private final Function<Player, CompletableFuture<Optional<Offer>>> load;
    private final Predicate<Player> ready;
    private final Supplier<LocalDate> today;
    private final Consumer<Runnable> onMain;
    private final DoubleFunction<String> rewardText;
    // Never accessed by the SQL worker. Retain a spent ticket until quit to deduplicate joins.
    @SuppressWarnings("PMD.UseConcurrentHashMap")
    private final Map<UUID, Session> sessions = new HashMap<>();

    DailyReminder(JavaPlugin plugin, Function<Player, CompletableFuture<Optional<Offer>>> load,
                  Predicate<Player> ready, Supplier<LocalDate> today, Consumer<Runnable> onMain,
                  DoubleFunction<String> rewardText) {
        this.plugin = plugin;
        this.load = load;
        this.ready = ready;
        this.today = today;
        this.onMain = onMain;
        this.rewardText = rewardText;
    }

    void join(Player player) {
        UUID id = player.getUniqueId();
        Session prior = sessions.get(id);
        if (prior != null && prior.player == player) return;
        if (prior != null) quit(prior.player);
        if (!eligible(player)) return;
        boolean returning = player.hasPlayedBefore();
        String delay = returning ? "returning-delay-seconds" : "new-player-delay-seconds";
        long seconds = Math.max(1L, Math.min(3600L,
            plugin.getConfig().getLong("daily.discovery." + delay, returning ? 20L : 120L)));
        Session session = new Session(player);
        sessions.put(id, session);
        session.task = plugin.getServer().getScheduler().runTaskLater(plugin,
            () -> begin(session), seconds * 20L);
    }

    private void begin(Session session) {
        if (session.started || !current(session)) return;
        session.started = true;
        session.task = null;
        load.apply(session.player).whenComplete((result, failure) -> {
            if (failure == null && result != null) {
                result.ifPresent(offer -> onMain.accept(() -> show(session, offer)));
            }
        });
    }

    private void show(Session session, Offer offer) {
        if (!current(session) || !offer.date().equals(today.get())) return;
        session.done = true;
        session.player.sendMessage(Component.text("Today's daily reward: ", RetentionPalette.CREAM)
            .append(Component.text(rewardText.apply(offer.amount()), RetentionPalette.GOLD))
            .append(Component.text(". Use "))
            .append(Component.text("/daily", RetentionPalette.GOLD))
            .append(Component.text(" to open the reward menu."))
            .clickEvent(ClickEvent.runCommand("/daily")));
    }

    void claimed(Player player, LocalDate claimDate, ZoneId zone) {
        if (!eligible(player) || !claimDate.equals(today.get())) return;
        var reset = claimDate.plusDays(1).atStartOfDay(zone);
        player.sendMessage(Component.text("Your next daily reward resets at ", RetentionPalette.CREAM)
            .append(Component.text(reset.toLocalDate() + " " + reset.toLocalTime() + " (" + zone.getId() + ")",
                RetentionPalette.PALE_GOLD))
            .append(Component.text(". Use "))
            .append(Component.text("/daily", RetentionPalette.GOLD))
            .append(Component.text(" after the reset.")));
    }

    private boolean current(Session session) {
        return sessions.get(session.player.getUniqueId()) == session && !session.done && eligible(session.player);
    }

    private boolean eligible(Player player) {
        return plugin.getConfig().getBoolean(ENABLED, false) && player.isOnline()
            && player.hasPermission("enthusia.tags.daily") && ready.test(player)
            && !DailyMaintenancePolicy.claimsPaused();
    }

    void dismiss(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session != null && session.player == player) session.cancel();
    }

    void quit(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session != null && session.player == player) {
            sessions.remove(player.getUniqueId());
            session.cancel();
        }
    }

    void clear() {
        sessions.values().forEach(Session::cancel);
        sessions.clear();
    }

    record Offer(LocalDate date, double amount) { }

    private static final class Session {
        private final Player player;
        private BukkitTask task;
        private boolean started;
        private boolean done;

        Session(Player player) { this.player = player; }
        void cancel() {
            done = true;
            if (task != null) task.cancel();
            task = null;
        }
    }
}
