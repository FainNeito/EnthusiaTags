package org.enthusia.tags;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntPredicate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/** Viewer-local, synchronous menu samples only. Never writes to player data. */
public final class PrivatePreview {
    private static final ThreadLocal<Player> CLOSING = new ThreadLocal<>();
    // Created, ticked and removed exclusively on the Bukkit server thread.
    private final Map<UUID, BukkitTask> active = new HashMap<>();

    public static void close(Player player) {
        transition(player, player::closeInventory);
    }

    public static void open(Player player, Inventory inventory) {
        transition(player, () -> player.openInventory(inventory));
    }

    private static void transition(Player player, Runnable changeView) {
        Player previous = CLOSING.get();
        try {
            CLOSING.set(player);
            changeView.run();
        } finally {
            if (previous == null) CLOSING.remove();
            else CLOSING.set(previous);
        }
    }

    public static boolean isClosing(Player viewer) {
        return CLOSING.get() == viewer;
    }

    public void play(JavaPlugin plugin, Player viewer, int frames, IntPredicate sample) {
        play(plugin, viewer, Math.clamp(frames, 1, 30), 2L, sample);
    }

    public void playPerTick(JavaPlugin plugin, Player viewer, int frames, IntPredicate sample) {
        play(plugin, viewer, Math.clamp(frames, 1, 120), 1L, sample);
    }

    private void play(JavaPlugin plugin, Player viewer, int frames, long period, IntPredicate sample) {
        UUID id = viewer.getUniqueId();
        stop(id);
        var world = viewer.getWorld();
        active.put(id, plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            private int frame;
            @Override public void run() {
                boolean keep = false;
                try {
                    keep = plugin.isEnabled() && viewer.isOnline() && viewer.getWorld() == world
                        && plugin.getServer().getPlayer(id) == viewer
                        && sample.test(frame) && ++frame < frames;
                } finally {
                    if (!keep) stop(id);
                }
            }
        }, 1L, period));
    }

    public void stop(UUID viewer) {
        BukkitTask task = active.remove(viewer);
        if (task != null) task.cancel();
    }

    public void stopAll() {
        active.values().forEach(BukkitTask::cancel);
        active.clear();
    }
}
