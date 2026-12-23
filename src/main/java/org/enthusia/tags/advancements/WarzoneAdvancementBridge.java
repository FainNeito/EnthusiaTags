package org.enthusia.tags.advancements;

import io.github.badgersmc.advancements.pilot.ProjectionService;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Material;
import org.enthusia.tags.advancements.domain.DuelMilestoneProgress;

final class WarzoneAdvancementBridge {
    private final Path file;
    private final StatsReader reader;
    // Published atomically by the background reader; sessions are main-thread-only.
    private volatile Snapshot latest;
    private final AtomicBoolean refreshing = new AtomicBoolean();
    private final Map<UUID, DuelMilestoneProgress> sessions = new HashMap<>();
    private final Map<UUID, Long> sessionStarted = new HashMap<>();
    @FunctionalInterface
    interface StatsReader { Map<UUID, DuelMilestoneProgress.Stats> read(Path path) throws Exception; }
    private record Snapshot(long readStarted, Map<UUID, DuelMilestoneProgress.Stats> players) {}
    void beginSession(UUID player) {
        sessions.remove(player);
        sessionStarted.put(player, System.nanoTime());
    }
    WarzoneAdvancementBridge(Path file) {
        this(file, path -> WarzoneStatsReader.parse(Files.readString(path, java.nio.charset.StandardCharsets.UTF_8)));
    }
    WarzoneAdvancementBridge(Path file, StatsReader reader) {
        this.file = file;
        this.reader = java.util.Objects.requireNonNull(reader, "reader");
    }
    void refresh() throws Exception {
        if (!refreshing.compareAndSet(false, true)) return;
        long started = System.nanoTime();
        try {
            latest = new Snapshot(started, reader.read(file));
        } catch (Exception failure) {
            latest = null;
            throw failure;
        } finally {
            refreshing.set(false);
        }
    }
    DuelMilestoneProgress.Update observe(UUID player) {
        var snapshot = latest;
        // A valid complete file can prove absence; a failed file cannot.
        Long joined = sessionStarted.get(player);
        var stats = snapshot == null || (joined != null && snapshot.readStarted() - joined < 0)
            ? null : snapshot.players().getOrDefault(player, new DuelMilestoneProgress.Stats(0, 0));
        if (WarzoneStatsReader.unreadable(stats)) stats = null;
        return sessions.computeIfAbsent(player, ignored -> new DuelMilestoneProgress()).observe(stats);
    }
    boolean evidenceAvailable(UUID player) {
        var snapshot = latest;
        Long joined = sessionStarted.get(player);
        return snapshot != null && joined != null && snapshot.readStarted() - joined >= 0
            && !WarzoneStatsReader.unreadable(snapshot.players().get(player));
    }

    /** Players whose stored duel record is damaged and therefore withheld. */
    int unreadablePlayers() {
        var snapshot = latest;
        return snapshot == null ? 0 : (int) snapshot.players().values().stream().filter(WarzoneStatsReader::unreadable).count();
    }

    void forget(UUID player) { sessions.remove(player); sessionStarted.remove(player); }
    static List<ProjectionService.Node> nodes(int baseY) {
        return List.of(
            node("welcome_to_thunderdome", null, "Welcome to the Thunderdome", "Send a valid Warzone Duel challenge.", Material.COMPASS, "TASK", 1, baseY),
            node("first_blood", "welcome_to_thunderdome", "Arena Initiate", "Win your first Warzone Duel (1 win).", Material.IRON_SWORD, "TASK", 2, baseY),
            node("unstoppable", "first_blood", "Arena Win Streak", "Achieve a best Warzone Duel win streak of 5.", Material.DIAMOND_SWORD, "CHALLENGE", 3, baseY - 1),
            node("gladiator", "unstoppable", "The Gladiator", "Win 50 Warzone Duels in total.", Material.NETHERITE_SWORD, "CHALLENGE", 4, baseY - 1),
            node("victor_spoils", "first_blood", "To the Victor Go the Spoils", "Withdraw at least one captured item from your duel vault.", Material.CHEST, "TASK", 3, baseY),
            node("price_for_peace", "victor_spoils", "A Price for Peace", "Complete a duel by mutual draw agreement.", Material.PAPER, "TASK", 4, baseY),
            node("my_house_my_rules", "first_blood", "My House, My Rules", "As the 1v1 challenger, win a kill-result duel using non-default rules.", Material.REDSTONE_TORCH, "CHALLENGE", 3, baseY + 1),
            node("adapt_and_overcome", "my_house_my_rules", "Adapt and Overcome", "Win a kill-result duel with Ender Pearls and Wind Charges disabled.", Material.SHIELD, "CHALLENGE", 4, baseY + 1),
            node("not_even_close", "adapt_and_overcome", "Not Even Close", "Win a 1v1 kill-result duel with less than two hearts remaining.", Material.GOLDEN_APPLE, "CHALLENGE", 5, baseY + 1),
            node("untamed", "unstoppable", "Untamed", "Achieve a best Warzone Duel win streak of 10.", Material.BLAZE_POWDER, "CHALLENGE", 4, baseY - 2),
            node("unbroken", "untamed", "Unbroken", "Achieve a best Warzone Duel win streak of 20.", Material.NETHER_STAR, "CHALLENGE", 5, baseY - 2),
            node("pit_champion", "gladiator", "Champion of the Pit", "Win 150 Warzone Duels in total.", Material.GOLDEN_HELMET, "CHALLENGE", 5, baseY - 1),
            node("eternal_champion", "pit_champion", "Eternal Champion", "Win 300 Warzone Duels in total.", Material.BEACON, "CHALLENGE", 6, baseY - 1),
            node("nine_lives", "not_even_close", "Nine Lives", "Win 9 separate 1v1 duels with less than two hearts remaining.", Material.TOTEM_OF_UNDYING, "CHALLENGE", 6, baseY + 1),
            node("quickdraw", "first_blood", "Quickdraw", "Win a 1v1 by kill within 30 seconds of the fight starting.", Material.CROSSBOW, "CHALLENGE", 3, baseY + 2),
            node("untouched", "quickdraw", "Untouched", "Win a 1v1 by kill without taking any damage.", Material.FEATHER, "CHALLENGE", 4, baseY + 2),
            node("known_threat", "first_blood", "Known Threat", "Defeat 10 different opponents by kill.", Material.PLAYER_HEAD, "CHALLENGE", 3, baseY + 3),
            node("nobody_left", "known_threat", "Nobody Left to Beat", "Defeat 50 different opponents by kill.", Material.WITHER_SKELETON_SKULL, "CHALLENGE", 4, baseY + 3),
            node("world_tour", "known_threat", "World Tour", "Win by kill on 3 different arena maps.", Material.FILLED_MAP, "CHALLENGE", 5, baseY + 3),
            node("better_together", "first_blood", "Better Together", "Win 10 2v2 duels by kill.", Material.SHIELD, "CHALLENGE", 3, baseY + 4),
            node("war_band", "better_together", "War Band", "Win 10 3v3 duels by kill.", Material.GOAT_HORN, "CHALLENGE", 4, baseY + 4),
            node("last_standing", "better_together", "Last One Standing", "Win a team duel by kill after standing alone against two or more.", Material.WHITE_BANNER, "CHALLENGE", 5, baseY + 4));
    }
    private static ProjectionService.Node node(String id, String parent, String title, String requirement,
                                                Material icon, String frame, int x, int y) {
        return new ProjectionService.Node("warzone_duels/" + id, parent == null ? null : "warzone_duels/" + parent,
            title, List.of("§7Warzone Duels", "§7Requirements:", "§f" + requirement,
                "§7Progress is read from WarzoneDuels.", "§7Rewards: None (advancement only)."), icon, frame, x, y);
    }
}
