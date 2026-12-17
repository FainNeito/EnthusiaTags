package org.enthusia.tags;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** One short-lived return per viewer. All operations run on the server thread. */
final class MenuPreviewReturn implements Listener {
    private final JavaPlugin plugin;
    private final Predicate<Player> personalView;
    private final Map<UUID, Object> pending = new HashMap<>();

    MenuPreviewReturn(JavaPlugin plugin) {
        this(plugin, viewer -> {
            var type = viewer.getOpenInventory().getType();
            return type == InventoryType.CRAFTING || type == InventoryType.CREATIVE;
        });
    }

    MenuPreviewReturn(JavaPlugin plugin, Predicate<Player> personalView) {
        this.plugin = plugin;
        this.personalView = personalView;
    }

    void play(Player viewer, long ticks, Runnable sample, Runnable resume) {
        UUID id = viewer.getUniqueId();
        var world = viewer.getWorld();
        Object ticket = new Object();
        pending.put(id, ticket);
        boolean scheduled = false;
        try {
            PrivatePreview.transition(viewer, sample);
            // A refused sample leaves its source menu open. Never queue a return for that click.
            if (!ticket.equals(pending.get(id)) || !free(viewer)) return;
            plugin.getServer().getScheduler().runTaskLater(plugin,
                () -> complete(viewer, id, world, ticket, resume), Math.clamp(ticks, 1L, 121L));
            scheduled = true;
        } finally {
            if (!scheduled) pending.remove(id, ticket);
        }
    }

    private void complete(Player viewer, UUID id, org.bukkit.World world, Object ticket, Runnable resume) {
        if (pending.remove(id, ticket) && plugin.isEnabled() && viewer.isOnline()
            && plugin.getServer().getPlayer(id) == viewer && viewer.getWorld() == world
            && !viewer.isDead() && free(viewer)) {
            PrivatePreview.transition(viewer, resume);
        }
    }

    private boolean free(Player viewer) {
        return personalView.test(viewer) && viewer.getItemOnCursor().isEmpty();
    }

    void clear() { pending.clear(); }

    // Do not steal focus even if an intervening screen is already closed by the last frame.
    @EventHandler(priority = EventPriority.MONITOR)
    public void opened(InventoryOpenEvent e) { pending.remove(e.getPlayer().getUniqueId()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void command(PlayerCommandPreprocessEvent e) { pending.remove(e.getPlayer().getUniqueId()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void quit(PlayerQuitEvent e) { pending.remove(e.getPlayer().getUniqueId()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void movedWorld(PlayerChangedWorldEvent e) { pending.remove(e.getPlayer().getUniqueId()); }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void teleport(PlayerTeleportEvent e) { pending.remove(e.getPlayer().getUniqueId()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void death(PlayerDeathEvent e) { pending.remove(e.getEntity().getUniqueId()); }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void damaged(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player player) pending.remove(player.getUniqueId());
    }
}
