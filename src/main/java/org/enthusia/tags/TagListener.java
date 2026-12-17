package org.enthusia.tags;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.enthusia.tags.rewards.RewardMenu;
import org.enthusia.tags.cosmetics.CosmeticsMenu;
import org.enthusia.tags.rewards.RewardService;

import java.util.Locale;

public final class TagListener implements Listener {
    private final TagService tagService;
    private final TagMenu tagMenu;
    private final RewardMenu rewardMenu;
    private final RewardService rewardService;
    private final LuckPermsPortableEntitlementGateway portableEntitlements;

    public TagListener(TagService tagService, RewardService rewardService) {
        this.tagService = tagService;
        this.tagMenu = new TagMenu(tagService);
        this.rewardMenu = new RewardMenu(rewardService, tagService);
        this.rewardService = rewardService;
        this.portableEntitlements = new LuckPermsPortableEntitlementGateway(tagService.getPlugin());
        // Non-short-circuit OR: both catalogs must install before the single reload.
        if (FrontierPortableTagCatalog.ensureInstalled(tagService.getPlugin())
            | HolidayTagCatalog.ensureInstalled(tagService.getPlugin())) {
            tagService.reloadAll();
        }
    }

    @EventHandler
    public void onAsyncPreLogin(AsyncPlayerPreLoginEvent event) {
        tagService.preloadPlayerBlocking(event.getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        tagService.loadPlayer(player);
        Bukkit.getScheduler().runTask(tagService.getPlugin(), () -> reconcilePortableEntitlements(player));
    }

    // Keep earned-title state through Bukkit HIGH and RoseChat HIGHEST presence rendering.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        tagService.unloadPlayer(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(tagService.getPlugin(), () -> tagService.requestNametagRefresh(event.getPlayer()));
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Bukkit.getScheduler().runTask(tagService.getPlugin(), () -> tagService.requestNametagRefresh(event.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleportEnd(PlayerTeleportEvent event) {
        Bukkit.getScheduler().runTask(tagService.getPlugin(), () -> tagService.requestNametagRefresh(event.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInvisibilityChange(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (event.getModifiedType() != PotionEffectType.INVISIBILITY) {
            return;
        }
        Bukkit.getScheduler().runTask(tagService.getPlugin(), () -> tagService.requestNametagRefresh(player));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        org.bukkit.inventory.Inventory top = event.getView().getTopInventory();
        InventoryHolder rawHolder = top.getHolder();
        if (!(rawHolder instanceof TagMenuHolder holder) || holder.getTagService() != tagService) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !player.hasPermission("enthusia.tags.use")) return;
        boolean sampleClick = event.getClick() == org.bukkit.event.inventory.ClickType.RIGHT;
        if (event.getClick() != org.bukkit.event.inventory.ClickType.LEFT && !sampleClick) return;
        if (event.getClickedInventory() != top || event.getRawSlot() < 0 || event.getRawSlot() >= top.getSize()) return;

        int slot = event.getRawSlot();
        TagDefinition sample = holder.sampleAt(slot);
        ItemStack clicked = top.getItem(slot);
        if (clicked == null || !clicked.hasItemMeta()) return;
        ItemMeta meta = clicked.getItemMeta();
        PersistentDataContainer data = meta.getPersistentDataContainer();

        Bukkit.getScheduler().runTask(tagService.getPlugin(), () -> {
            if(!player.isOnline() || !player.hasPermission("enthusia.tags.use") || player.getOpenInventory().getTopInventory()!=top) return;
            if (sampleClick || (holder.samplesOnly() && TagMenu.CONTENT_SLOTS.contains(slot))) {
                if (sample != null && holder.sampleAt(slot) == sample && clicked.equals(top.getItem(slot))
                        && sample.getId().equalsIgnoreCase(
                        data.get(tagMenu.getTagIdKey(), PersistentDataType.STRING))) {
                    var tags = java.util.List.of(sample);
                    tagService.previewMenu(player, TagService.previewTicks(tags),
                        () -> tagService.previewTags(player, tags), () -> {
                            if (tagService.canSample(player, sample)
                                && (!holder.isPreview() || player.hasPermission("enthusia.tags.admin"))) {
                                player.openInventory(tagMenu.create(player, holder.getFilter(),
                                    holder.getPage(), holder.isPreview()));
                            }
                        });
                }
                return;
            }
            if (data.has(tagMenu.getRewardsKey(), PersistentDataType.BYTE)) {
                if (!rewardService.isAvailable()) {
                    player.sendMessage(message("rewards-service-unavailable"));
                    return;
                }
                if(player.hasPermission("enthusia.tags.rewards")) player.openInventory(rewardMenu.create(player));
                return;
            }
            if (data.has(tagMenu.getCosmeticsKey(), PersistentDataType.BYTE)) {
                CosmeticsMenu cosmetics = new CosmeticsMenu(
                    tagService.getPlugin().getCosmeticsService(), tagService, tagService.getMessages());
                if(player.hasPermission("enthusia.cosmetics.use")) player.openInventory(cosmetics.createMain(player, holder.isPreview()));
                return;
            }
            if (data.has(tagMenu.getCloseKey(), PersistentDataType.BYTE)) {
                player.closeInventory();
                return;
            }
            if (data.has(tagMenu.getPreviewKey(), PersistentDataType.BYTE)) {
                if (!player.hasPermission("enthusia.tags.admin")) {
                    player.sendMessage(message("no-permission"));
                    return;
                }
                player.openInventory(tagMenu.create(player, holder.getFilter(), holder.getPage(), !holder.isPreview()));
                return;
            }
            String filter = data.get(tagMenu.getFilterKey(), PersistentDataType.STRING);
            if (filter != null) {
                var next = tagMenu.create(player, filter, 0, holder.isPreview());
                if (TagMenu.CATALOG.equals(filter) || holder.samplesOnly()) PrivatePreview.open(player, next);
                else player.openInventory(next);
                return;
            }
            if (data.has(tagMenu.getPrevKey(), PersistentDataType.BYTE)) {
                openPage(player, holder, -1);
                return;
            }
            if (data.has(tagMenu.getNextKey(), PersistentDataType.BYTE)) {
                openPage(player, holder, 1);
                return;
            }
            if (holder.samplesOnly()) return;
            if (data.has(tagMenu.getClearKey(), PersistentDataType.BYTE)) {
                if (holder.isPreview()) {
                    player.sendMessage(message("admin-preview-readonly"));
                    return;
                }
                tagService.setSelectedTag(player, null);
                player.sendMessage(message("tag-cleared-self"));
                player.openInventory(tagMenu.create(player, holder.getFilter(), holder.getPage(), false));
                return;
            }

            String tagId = data.get(tagMenu.getTagIdKey(), PersistentDataType.STRING);
            if (tagId == null) return;
            if (holder.isPreview()) {
                player.sendMessage(message("admin-preview-readonly"));
                return;
            }
            boolean updated = tagService.setSelectedTag(player, tagId);
            player.sendMessage(updated ? message("tag-selected-self") : message("tag-not-owned-self"));
            player.openInventory(tagMenu.create(player, holder.getFilter(), holder.getPage(), false));
        });
    }

    private void openPage(Player player, TagMenuHolder holder, int delta) {
        var next = tagMenu.create(player, holder.getFilter(), holder.getPage() + delta, holder.isPreview());
        if (holder.samplesOnly()) PrivatePreview.open(player, next);
        else player.openInventory(next);
    }

    @EventHandler public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if(event.getView().getTopInventory().getHolder() instanceof TagMenuHolder) event.setCancelled(true);
    }
    private void reconcilePortableEntitlements(Player player) {
        if (!player.isOnline()) {
            return;
        }
        PlayerTagData data = tagService.getPlayerData(player.getUniqueId());
        for (FrontierPortableTagCatalog.SystemTag tag : FrontierPortableTagCatalog.tags()) {
            reconcilePortableEntitlement(player, data, tag);
        }
    }

    private void reconcilePortableEntitlement(Player player, PlayerTagData data,
                                              FrontierPortableTagCatalog.SystemTag tag) {
        String tagId = tag.id().toLowerCase(Locale.ROOT);
        LuckPermsPortableEntitlementGateway.Status status =
            portableEntitlements.status(player.getUniqueId(), tag.permission());
        if (status == LuckPermsPortableEntitlementGateway.Status.UNKNOWN) {
            return;
        }

        boolean owned = data.getOwnedTags().contains(tagId);
        if (status == LuckPermsPortableEntitlementGateway.Status.PRESENT) {
            if (!owned) {
                grantPortableTag(player, tag, tagId);
            }
            return;
        }
        if (owned) {
            tagService.revokeTag(player.getUniqueId(), tagId);
        }
    }

    private void grantPortableTag(Player player, FrontierPortableTagCatalog.SystemTag tag, String tagId) {
        tagService.grantTagPersisted(player.getUniqueId(), tagId).thenAccept(success -> {
            if (!success) {
                tagService.getPlugin().getLogger().warning(
                    "Could not project portable entitlement " + tag.permission() + " into tag " + tagId);
            }
        });
    }

    private Component message(String key) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(tagService.getMessages().get(key));
    }
}
