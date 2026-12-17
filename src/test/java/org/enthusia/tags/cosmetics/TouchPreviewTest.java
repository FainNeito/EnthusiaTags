package org.enthusia.tags.cosmetics;

import java.util.ArrayList;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitScheduler;
import org.enthusia.tags.EnthusiaTagsPlugin;
import org.enthusia.tags.Messages;
import org.enthusia.tags.TagService;
import org.enthusia.tags.rewards.RewardService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class TouchPreviewTest {
    @Test void publicTapAndRightShortcutCanOnlyPlayTheStillBoundSample() {
        var plugin = mock(EnthusiaTagsPlugin.class);
        when(plugin.namespace()).thenReturn("enthusiatags");
        when(plugin.getName()).thenReturn("EnthusiaTags");
        var tags = mock(TagService.class);
        doAnswer(c -> { ((Runnable)c.getArgument(2)).run(); return null; })
            .when(tags).previewMenu(any(), anyLong(), any(), any());
        when(tags.getPlugin()).thenReturn(plugin);
        var service = mock(CosmeticsService.class);
        var listener = new CosmeticsListener(service, tags, mock(Messages.class), mock(RewardService.class));
        var holder = new CosmeticsMenuHolder(service, "trail", 1, false, true);
        var effect = mock(CosmeticDefinition.class);
        when(effect.getId()).thenReturn("example");
        holder.bindSample(19, effect);
        var top = mock(Inventory.class);
        when(top.getSize()).thenReturn(54);
        when(top.getHolder()).thenReturn(holder);
        var view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(top);
        var player = mock(Player.class);
        when(player.isOnline()).thenReturn(true);
        when(player.hasPermission("enthusia.cosmetics.use")).thenReturn(true);
        when(player.getOpenInventory()).thenReturn(view);
        var event = mock(InventoryClickEvent.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getView()).thenReturn(view);
        when(event.getClickedInventory()).thenReturn(top);
        when(event.getRawSlot()).thenReturn(19);
        var item = mock(ItemStack.class);
        when(top.getItem(19)).thenReturn(item);
        var meta = mock(ItemMeta.class);
        when(item.hasItemMeta()).thenReturn(true);
        when(item.getItemMeta()).thenReturn(meta);
        var data = mock(PersistentDataContainer.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        when(data.get(new NamespacedKey("enthusiatags", "cosmetic_id"), PersistentDataType.STRING)).thenReturn("example");
        var scheduler = mock(BukkitScheduler.class);
        var queued = new ArrayList<Runnable>();
        doAnswer(c -> { queued.add(c.getArgument(1)); return null; }).when(scheduler).runTask(eq(plugin), any(Runnable.class));
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            when(event.getClick()).thenReturn(ClickType.LEFT);
            listener.onInventoryClick(event);
            queued.removeFirst().run();
            verify(service).preview(player, effect);
            when(event.getClick()).thenReturn(ClickType.RIGHT);
            listener.onInventoryClick(event);
            queued.removeFirst().run();
            when(event.getClick()).thenReturn(ClickType.LEFT);
            listener.onInventoryClick(event);
            holder.bindSample(19, mock(CosmeticDefinition.class));
            queued.removeFirst().run();
            verify(service, times(2)).preview(any(), any());
            verify(service, never()).toggleCosmetic(any(), any());
        }
    }
}
