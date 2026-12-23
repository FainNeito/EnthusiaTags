package org.enthusia.tags;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.enthusia.tags.api.TagVisibilityService;
import org.enthusia.tags.rewards.RewardService;

import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class TagService implements TagVisibilityService {
    private final EnthusiaTagsPlugin plugin;
    private final Messages messages;
    private final PerformanceMonitor performanceMonitor;
    private final TagRegistry registry = new TagRegistry();
    private final PrivatePreview samples = new PrivatePreview();
    private final MenuPreviewReturn menuReturns;
    private static final int TAG_FRAMES = 24;
    private final PlaceholderRegistry placeholderRegistry = new PlaceholderRegistry();
    private final PlaceholderApiHook placeholderApiHook = new PlaceholderApiHook();
    private final VanishHook vanishHook = new VanishHook();
    private final Map<UUID, PlayerTagData> cache = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<PlayerTagData>> pendingLoads = new ConcurrentHashMap<>();
    private final Object loadLock = new Object();
    private final Map<UUID, Set<Object>> suppressionOwners = new ConcurrentHashMap<>();

    private TagStorage storage;
    private volatile String lineFormat;
    private volatile String guiTitle;
    private volatile String clearItemName;
    private volatile String noTagsItemName;
    private BukkitTask vanishTask;
    private NametagRefreshCoordinator refreshCoordinator;
    private AutoCloseable placeholderExpansion = () -> { };

    public TagService(EnthusiaTagsPlugin plugin, Messages messages, PerformanceMonitor performanceMonitor) {
        this.plugin = plugin;
        this.menuReturns = new MenuPreviewReturn(plugin);
        this.messages = messages;
        this.performanceMonitor = performanceMonitor;
    }

    public void enable() {
        plugin.getServer().getPluginManager().registerEvents(menuReturns, plugin);
        ensureConfigDefaults();
        reloadConfigValues();
        placeholderRegistry.register("player", Player::getName);
        initStorage();
        loadConfigTags();
        vanishHook.reload(plugin);
        refreshCoordinator = new NametagRefreshCoordinator(NametagRefreshBridgeFactory.create(plugin));
        placeholderExpansion = PlaceholderExpansionRegistrar.register(plugin, this);
        startVanishWatcher();
        for (Player player : Bukkit.getOnlinePlayers()) {
            preloadPlayer(player.getUniqueId());
            loadPlayer(player);
        }
    }

    public void disable() {
        menuReturns.clear();
        samples.stopAll();
        stopVanishWatcher();
        closePlaceholderExpansion();
        if (refreshCoordinator != null) {
            refreshCoordinator.close();
            refreshCoordinator = null;
        }
        synchronized (loadLock) {
            pendingLoads.clear();
            cache.clear();
        }
        suppressionOwners.clear();
        if (storage != null) {
            storage.close();
        }
    }

    public void preloadPlayer(UUID playerId) {
        loadDataAsync(playerId);
    }

    public void preloadPlayerBlocking(UUID playerId) {
        CompletableFuture<PlayerTagData> attempt = new CompletableFuture<>();
        CompletableFuture<PlayerTagData> previous;
        synchronized (loadLock) {
            if (cache.containsKey(playerId)) return;
            previous = pendingLoads.put(playerId, attempt);
        }
        if (previous != null) previous.cancel(false);
        try {
            finishLoad(playerId, attempt, storage.loadNow(playerId), null);
        } catch (SQLException ex) {
            finishLoad(playerId, attempt, null, ex);
        }
    }

    public void loadPlayer(Player player) {
        UUID playerId = player.getUniqueId();
        loadDataAsync(playerId).thenRun(() -> scheduleRefresh(playerId, TagRefreshReason.PLAYER_DATA_LOADED));
    }

    public void unloadPlayer(Player player) {
        samples.stop(player.getUniqueId());
        CompletableFuture<PlayerTagData> pending;
        synchronized (loadLock) {
            cache.remove(player.getUniqueId());
            pending = pendingLoads.remove(player.getUniqueId());
        }
        if (pending != null) pending.cancel(false);
    }

    public void reloadAll() {
        menuReturns.clear();
        samples.stopAll();
        ensureConfigDefaults();
        reloadConfigValues();
        registry.clear();
        loadConfigTags();
        vanishHook.reload(plugin);
        startVanishWatcher();
        for (Player player : Bukkit.getOnlinePlayers()) {
            requestNametagRefresh(player, TagRefreshReason.RELOADED);
        }
    }

    public void reloadConfigValues() {
        plugin.reloadConfig();
        lineFormat = TagTextFormat.canonicalMiniMessage(
            plugin.getConfig().getString("line-format", "<gray>[{tag}<gray>]"));
        guiTitle = plugin.getConfig().getString("gui-title", "Your Tags");
        clearItemName = plugin.getConfig().getString("clear-item-name", "&cClear Tag");
        noTagsItemName = plugin.getConfig().getString("no-tags-item-name", "&7No tags yet");
    }

    /**
     * Retained for command compatibility. UnlimitedNametags now owns nametag positioning.
     */
    @Deprecated(forRemoval = false)
    public void setDisplayOffset(double ignoredOffset) {
        plugin.getLogger().warning("Ignored legacy display offset " + ignoredOffset
            + "; configure positioning in UnlimitedNametags.");
    }

    public TagRegistry getRegistry() {
        return registry;
    }

    public EnthusiaTagsPlugin getPlugin() {
        return plugin;
    }

    public Messages getMessages() {
        return messages;
    }

    public PlaceholderRegistry getPlaceholderRegistry() {
        return placeholderRegistry;
    }

    public String getGuiTitle() {
        return guiTitle;
    }

    public String getClearItemName() {
        return clearItemName;
    }

    public String getNoTagsItemName() {
        return noTagsItemName;
    }

    public void registerTag(TagDefinition tag) {
        TagDefinition canonical = new TagDefinition(
            tag.getId(),
            TagTextFormat.canonicalMiniMessage(tag.getDisplayName()),
            TagTextFormat.canonicalMiniMessage(tag.getTagText()),
            tag.getIcon(),
            tag.getDescription(),
            tag.getHiddenUntilReward(),
            tag.animation()
        );
        registry.register(canonical);
        refreshSelectedForTag(canonical.getId());
    }

    public void unregisterTag(String tagId) {
        registry.unregister(tagId);
        refreshSelectedForTag(tagId);
    }

    public boolean createTag(String id, String displayName, String tagText) {
        String key = id.toLowerCase(Locale.ROOT);
        if (registry.get(key) != null) {
            return false;
        }
        String canonicalDisplay = TagTextFormat.canonicalMiniMessage(displayName);
        String canonicalText = TagTextFormat.canonicalMiniMessage(tagText);
        plugin.getConfig().set("tags." + key + ".display-name", canonicalDisplay);
        plugin.getConfig().set("tags." + key + ".tag-text", canonicalText);
        plugin.getConfig().set("tags." + key + ".icon", "NAME_TAG");
        plugin.saveConfig();
        registerTag(new TagDefinition(key, canonicalDisplay, canonicalText, Material.NAME_TAG, List.of()));
        return true;
    }

    public boolean updateTagText(String id, String tagText) {
        String key = id.toLowerCase(Locale.ROOT);
        TagDefinition existing = registry.get(key);
        if (existing == null) {
            return false;
        }
        String canonicalText = TagTextFormat.canonicalMiniMessage(tagText);
        String configured = HolidayTagCatalog.configuredId(plugin.getConfig(), key);
        plugin.getConfig().set("tags." + configured + ".tag-text", canonicalText);
        plugin.saveConfig();
        registerTag(new TagDefinition(key, existing.getDisplayName(), canonicalText,
            existing.getIcon(), existing.getDescription(), existing.getHiddenUntilReward(), NewYearLettering.afterEdit(existing)));
        return true;
    }

    public void grantTag(UUID playerId, String tagId) {
        grantTagPersisted(playerId, tagId);
    }

    public CompletableFuture<Boolean> grantTagPersisted(UUID playerId, String tagId) {
        String lowered = tagId.toLowerCase(Locale.ROOT);
        if (registry.get(lowered) == null) {
            return CompletableFuture.completedFuture(false);
        }
        return loadDataAsync(playerId).thenCompose(data -> persistGrant(playerId, lowered, data))
            .exceptionally(throwable -> {
                plugin.getLogger().warning("Failed to load tags before granting " + lowered + " to " + playerId
                    + ": " + throwable.getMessage());
                return false;
            });
    }

    private CompletableFuture<Boolean> persistGrant(UUID playerId, String lowered, PlayerTagData data) {
        boolean alreadyOwned = data.getOwnedTags().contains(lowered);
        data.getOwnedTags().add(lowered);
        scheduleRefresh(playerId, TagRefreshReason.GRANTED);
        return storage.grantTagAsync(playerId, lowered).handle((ignored, throwable) -> {
            if (throwable == null) {
                data.confirm(lowered);
                return true;
            }
            if (!alreadyOwned) {
                data.getOwnedTags().remove(lowered);
                scheduleRefresh(playerId, TagRefreshReason.REVOKED);
            }
            plugin.getLogger().warning("Failed to grant tag " + lowered + " to " + playerId + ": "
                + throwable.getMessage());
            return false;
        });
    }

    public CompletableFuture<TagAdminResult> grantTagAsync(OfflinePlayer player, String tagId) {
        if (player == null) {
            return CompletableFuture.completedFuture(TagAdminResult.PLAYER_NOT_FOUND);
        }
        String lowered = tagId.toLowerCase(Locale.ROOT);
        if (registry.get(lowered) == null) {
            return CompletableFuture.completedFuture(TagAdminResult.UNKNOWN_TAG);
        }
        return loadDataAsync(player.getUniqueId()).thenCompose(data -> {
            data.getOwnedTags().add(lowered);
            cache.put(player.getUniqueId(), data);
            scheduleRefresh(player.getUniqueId(), TagRefreshReason.GRANTED);
            return storage.grantTagAsync(player.getUniqueId(), lowered).handle((ignored, throwable) -> {
                if (throwable == null) {
                    data.confirm(lowered);
                } else {
                    plugin.getLogger().warning("Failed to grant tag " + lowered + " to " + player.getUniqueId() + ": "
                        + throwable.getMessage());
                }
                return TagAdminResult.SUCCESS;
            });
        });
    }

    public void revokeTag(UUID playerId, String tagId) {
        String lowered = tagId.toLowerCase(Locale.ROOT);
        loadDataAsync(playerId).thenAccept(data -> revokeLoadedTag(playerId, lowered, data))
            .exceptionally(throwable -> {
                plugin.getLogger().warning("Failed to load tags before revoking " + lowered + " from " + playerId
                    + ": " + throwable.getMessage());
                return null;
            });
    }

    private void revokeLoadedTag(UUID playerId, String lowered, PlayerTagData data) {
        data.forget(lowered);
        data.getOwnedTags().remove(lowered);
        if (lowered.equalsIgnoreCase(data.getSelectedTag())) {
            data.setSelectedTag(null);
        }
        scheduleRefresh(playerId, TagRefreshReason.REVOKED);
        storage.revokeTagAsync(playerId, lowered).exceptionally(throwable -> {
            plugin.getLogger().warning("Failed to revoke tag " + lowered + " from " + playerId + ": " + throwable.getMessage());
            return null;
        });
        storage.setSelectedTagAsync(playerId, data.getSelectedTag()).exceptionally(throwable -> null);
    }

    public CompletableFuture<TagAdminResult> revokeTagAsync(OfflinePlayer player, String tagId) {
        if (player == null) {
            return CompletableFuture.completedFuture(TagAdminResult.PLAYER_NOT_FOUND);
        }
        String lowered = tagId.toLowerCase(Locale.ROOT);
        if (registry.get(lowered) == null) {
            return CompletableFuture.completedFuture(TagAdminResult.UNKNOWN_TAG);
        }
        return loadDataAsync(player.getUniqueId()).thenApply(data -> {
            cache.put(player.getUniqueId(), data);
            revokeTag(player.getUniqueId(), lowered);
            return TagAdminResult.SUCCESS;
        });
    }

    /** Resolves only current public styles, independently of the equipped tag and provider output. */
    public boolean canSample(Player viewer, TagDefinition tag) {
        if (tag == null || registry.get(tag.getId()) != tag || !viewer.hasPermission("enthusia.tags.use")) return false;
        try {
            var rewards = plugin.getRewardService();
            if (rewards == null || !rewards.isAvailable() || rewards.blocksSample(viewer, tag)) return false;
            return sampleVisible(viewer, tag, rewards);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private static boolean sampleVisible(Player viewer, TagDefinition tag, RewardService rewards) {
        if ("first_crowned".equalsIgnoreCase(tag.getId())) {
            // The early catalog shipped this title without linking its private reward.
            var source = rewards.getRewards().get("prestige_first_6");
            if (source == null || !source.isHiddenUntilEarned() || !rewards.canReveal(viewer, source)) return false;
        }
        return tag.getHiddenUntilReward() == null || rewards.canRevealTag(viewer, tag);
    }

    /** Main thread, after click validation. The menu owner must recheck access and render fresh on return. */
    public void previewMenu(Player viewer, long ticks, Runnable sample, Runnable resume) {
        menuReturns.play(viewer, ticks, sample, resume);
    }

    public static long previewTicks(List<TagDefinition> choices) {
        int frames = smoothFrames(choices);
        if (frames > 0) return Math.max(40L, Math.min(120, frames) + 1L);
        return choices.stream().anyMatch(tag -> tag.animation() != null) ? 2L * TAG_FRAMES : 40L;
    }

    private static int smoothFrames(List<TagDefinition> choices) {
        return choices.stream().map(TagDefinition::animation).filter(java.util.Objects::nonNull)
            .mapToInt(animation -> animation.frames().size()).max().orElse(0);
    }

    public void previewTags(Player viewer, List<TagDefinition> definitions) {
        var choices = List.copyOf(definitions);
        if (!viewer.isOnline() || choices.isEmpty() || !choices.stream().allMatch(tag -> canSample(viewer, tag))) return;
        samples.stop(viewer.getUniqueId());
        PrivatePreview.close(viewer);
        var first = sampleFrame(viewer, choices, 0L);
        if (choices.stream().anyMatch(tag -> tag.getId().startsWith("koth_") || DuelCollection.owns(tag.getId()))) viewer.sendMessage(first);
        viewer.sendActionBar(first);
        if (choices.stream().noneMatch(tag -> tag.animation() != null)) return;
        int smoothFrames = smoothFrames(choices);
        long step = smoothFrames == 0 ? 100L : EquippedTagAnimation.NEW_YEAR_FRAME_MILLIS;
        java.util.function.IntPredicate advance = frame -> {
            if (!choices.stream().allMatch(tag -> canSample(viewer, tag))) return false;
            viewer.sendActionBar(sampleFrame(viewer, choices, (frame + 1) * step));
            return true;
        };
        if (smoothFrames == 0) samples.play(plugin, viewer, TAG_FRAMES, advance);
        else samples.playPerTick(plugin, viewer, smoothFrames, advance);
    }

    private net.kyori.adventure.text.Component sampleFrame(Player viewer, List<TagDefinition> choices, long elapsed) {
        String template = lineFormat == null ? "<gray>[{tag}<gray>]" : lineFormat;
        var result = net.kyori.adventure.text.Component.text();
        for (TagDefinition tag : choices) {
            var rendered = TagPlaceholderRenderer.render(template, tag, viewer.getName(),
                java.util.function.UnaryOperator.identity(), elapsed);
            result.append(TagTextFormat.deserializeCompat(rendered.miniMessage())).appendSpace();
        }
        if (!template.contains("{player}")) result.append(net.kyori.adventure.text.Component.text(viewer.getName()));
        return result.build();
    }

    public boolean setSelectedTag(Player player, String tagId) {
        String normalized = tagId == null ? null : tagId.toLowerCase(Locale.ROOT);
        PlayerTagData data = cache.get(player.getUniqueId());
        if (data == null) {
            preloadPlayer(player.getUniqueId());
            return false;
        }
        if (normalized != null && (registry.get(normalized) == null || !data.getOwnedTags().contains(normalized))) {
            return false;
        }
        data.setSelectedTag(normalized);
        requestNametagRefresh(player, normalized == null ? TagRefreshReason.CLEARED : TagRefreshReason.SELECTED);
        storage.setSelectedTagAsync(player.getUniqueId(), normalized).exceptionally(throwable -> {
            plugin.getLogger().warning("Failed to set selected tag for " + player.getUniqueId() + ": " + throwable.getMessage());
            return null;
        });
        return true;
    }

    public CompletableFuture<TagAdminResult> setSelectedTagAsync(OfflinePlayer player, String tagId) {
        if (player == null) {
            return CompletableFuture.completedFuture(TagAdminResult.PLAYER_NOT_FOUND);
        }
        String normalized = tagId == null ? null : tagId.toLowerCase(Locale.ROOT);
        if (normalized != null && registry.get(normalized) == null) {
            return CompletableFuture.completedFuture(TagAdminResult.UNKNOWN_TAG);
        }
        return loadDataAsync(player.getUniqueId()).thenCompose(data -> {
            if (normalized != null && !data.getOwnedTags().contains(normalized)) {
                return CompletableFuture.completedFuture(TagAdminResult.TAG_NOT_OWNED);
            }
            data.setSelectedTag(normalized);
            cache.put(player.getUniqueId(), data);
            scheduleRefresh(player.getUniqueId(), normalized == null ? TagRefreshReason.CLEARED : TagRefreshReason.SELECTED);
            return storage.setSelectedTagAsync(player.getUniqueId(), normalized).handle((ignored, throwable) -> {
                if (throwable != null) {
                    plugin.getLogger().warning("Failed to set selected tag for " + player.getUniqueId() + ": "
                        + throwable.getMessage());
                }
                return TagAdminResult.SUCCESS;
            });
        });
    }

    public CompletableFuture<PlayerTagData> getPlayerDataAsync(UUID playerId) {
        return loadDataAsync(playerId);
    }

    /** A same-name custom tag is not proof that the complete KOTH collection is installed. */
    public boolean kothBundleAvailable(String tagId) {
        return plugin.getCosmeticsService() != null && plugin.getCosmeticsService().hasKothBundle(tagId);
    }

    public boolean previewKothCosmetic(Player player, String tagId, int index) {
        return plugin.getCosmeticsService() != null
            && plugin.getCosmeticsService().previewKothCosmetic(player, tagId, index);
    }

    public boolean canShowCosmetic(Player player) {
        return player != null && !isSuppressed(player.getUniqueId()) && !vanishHook.isVanished(player);
    }

    /** Cache-only: no main-thread database calls or placeholder ownership. */
    public boolean canUseEarnedCosmetic(UUID playerId, TagDefinition expected) {
        PlayerTagData data = cache.get(playerId);
        return data != null && expected != null && expected.getHiddenUntilReward() == null
            && registry.get(expected.getId()) == expected && data.ownsPersisted(expected.getId())
            && !isSuppressed(playerId) && !data.isVanished();
    }

    public PlayerTagData getPlayerData(UUID playerId) {
        PlayerTagData data = cache.get(playerId);
        if (data != null) return data;
        preloadPlayer(playerId);
        // Presentation placeholders must never become authoritative ownership snapshots.
        return cache.getOrDefault(playerId, new PlayerTagData());
    }

    public TagPlaceholderOutput getPlaceholderOutput(UUID playerId, Player player) {
        return getPlaceholderOutput(playerId, player, player == null ? "" : player.getName());
    }

    TagPlaceholderOutput getPlaceholderOutput(UUID playerId, Player player, String playerName) {
        return getPlaceholderOutput(playerId, player, playerName, null);
    }

    TagPlaceholderOutput getPlaceholderOutput(UUID playerId, Player player, String playerName, Long elapsedMillis) {
        PlayerTagData data = cache.get(playerId);
        return CachedTagPlaceholderResolver.resolve(data, registry, isSuppressed(playerId),
            lineFormat, playerName, line -> {
                String internal = player == null ? line : placeholderRegistry.apply(player, line);
                return player == null ? internal : placeholderApiHook.apply(player, internal);
            }, tag -> tag.getHiddenUntilReward() == null ||
                (plugin.getRewardService() != null && plugin.getRewardService().canRevealTag(playerId, tag)), elapsedMillis);
    }

    public void requestNametagRefresh(Player player) {
        requestNametagRefresh(player, TagRefreshReason.PLAYER_LIFECYCLE);
    }

    void requestNametagRefresh(Player player, TagRefreshReason reason) {
        if (player == null || !player.isOnline()) {
            return;
        }
        PlayerTagData data = cache.get(player.getUniqueId());
        if (data != null) {
            data.setVanished(vanishHook.isVanished(player));
        }
        if (refreshCoordinator != null) {
            performanceMonitor.increment("tags.refresh");
            refreshCoordinator.request(player.getUniqueId(), reason);
        }
    }

    @Override
    public void suppress(UUID playerId, Object owner) {
        if (playerId == null || owner == null) {
            return;
        }
        suppressionOwners.computeIfAbsent(playerId, unused -> ConcurrentHashMap.newKeySet()).add(owner);
        scheduleRefresh(playerId, TagRefreshReason.SUPPRESSED);
    }

    @Override
    public void unsuppress(UUID playerId, Object owner) {
        if (playerId == null || owner == null) {
            return;
        }
        Set<Object> owners = suppressionOwners.get(playerId);
        if (owners == null) {
            return;
        }
        owners.remove(owner);
        if (!owners.isEmpty()) {
            return;
        }
        suppressionOwners.remove(playerId, owners);
        scheduleRefresh(playerId, TagRefreshReason.UNSUPPRESSED);
    }

    @Override
    public boolean isSuppressed(UUID playerId) {
        Set<Object> owners = suppressionOwners.get(playerId);
        return owners != null && !owners.isEmpty();
    }

    private CompletableFuture<PlayerTagData> loadDataAsync(UUID playerId) {
        CompletableFuture<PlayerTagData> attempt;
        synchronized (loadLock) {
            PlayerTagData cachedData = cache.get(playerId);
            if (cachedData != null) return CompletableFuture.completedFuture(cachedData);
            CompletableFuture<PlayerTagData> pending = pendingLoads.get(playerId);
            if (pending != null) return pending;
            attempt = new CompletableFuture<>();
            pendingLoads.put(playerId, attempt);
        }
        try {
            storage.loadAsync(playerId).whenComplete((data, failure) -> finishLoad(playerId, attempt, data, failure));
        } catch (RuntimeException failure) {
            finishLoad(playerId, attempt, null, failure);
        }
        return attempt;
    }

    private void finishLoad(UUID playerId, CompletableFuture<PlayerTagData> attempt,
                            TagStorage.StoredTagData stored, Throwable failure) {
        PlayerTagData loaded = failure == null ? toPlayerTagData(stored) : null;
        boolean current;
        synchronized (loadLock) {
            current = attempt.equals(pendingLoads.get(playerId));
            if (current) {
                if (loaded != null) cache.put(playerId, loaded);
                pendingLoads.remove(playerId, attempt);
            }
        }
        if (!current) {
            attempt.cancel(false);
            return;
        }
        if (failure != null) {
            plugin.getLogger().warning("Failed to load tags for " + playerId + ": " + failure.getMessage());
            attempt.completeExceptionally(failure);
        } else {
            attempt.complete(loaded);
            scheduleRefresh(playerId, TagRefreshReason.PLAYER_DATA_LOADED);
        }
    }

    private PlayerTagData toPlayerTagData(TagStorage.StoredTagData data) {
        PlayerTagData state = new PlayerTagData();
        state.getOwnedTags().addAll(data.ownedTags());
        data.ownedTags().forEach(state::confirm);
        state.setSelectedTag(data.selectedTag() == null ? null : data.selectedTag().toLowerCase(Locale.ROOT));
        return state;
    }

    private void initStorage() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            plugin.getLogger().warning("Failed to create data folder.");
        }
        storage = new TagStorage(new File(dataFolder, "tags.db"), performanceMonitor);
        try {
            storage.init();
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to initialize tag database: " + ex.getMessage());
        }
    }

    private void loadConfigTags() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("tags");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            String displayName = section.getString(id + ".display-name", id);
            String tagText = section.getString(id + ".tag-text", displayName);
            String iconName = section.getString(id + ".icon", "NAME_TAG");
            Material icon = Material.matchMaterial(iconName);
            List<String> description = section.getStringList(id + ".description");
            TagDefinition definition = new TagDefinition(HolidayTagCatalog.registryId(id), displayName, tagText,
                icon == null ? Material.NAME_TAG : icon, description, privateRewardReference(section, id),
                EquippedTagAnimation.from(section.getString(id + ".animation-text")));
            registerTag(NewYearLettering.present(definition, !section.contains(id + ".animation-text")
                && plugin.getConfig().getBoolean("new-year-2027.pack-fonts", true)));
        }
    }

    static String privateRewardReference(ConfigurationSection section, String id) {
        String path = id + ".hidden-until-reward";
        if ("remembered".equalsIgnoreCase(id)) {
            if (!section.contains(path)) return "last_watch_remembered_2026";
            String configured = section.getString(path);
            return "last_watch_remembered_2026".equals(configured) ? configured : "__invalid_private_reward__";
        }
        if (!section.contains(path)) return null;
        String reference = section.getString(path);
        // A blank or malformed reference is intentionally unresolvable, never public.
        return reference == null || reference.isBlank() ? "__invalid_private_reward__" : reference;
    }

    private void refreshSelectedForTag(String tagId) {
        String lowered = tagId.toLowerCase(Locale.ROOT);
        for (Map.Entry<UUID, PlayerTagData> entry : cache.entrySet()) {
            if (lowered.equals(entry.getValue().getSelectedTag())) {
                scheduleRefresh(entry.getKey(), TagRefreshReason.TAG_DEFINITION_CHANGED);
            }
        }
    }

    private void startVanishWatcher() {
        stopVanishWatcher();
        long interval = Math.max(20L, plugin.getConfig().getLong("performance.tag-visibility-refresh-ticks", 100L));
        vanishTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshVanishStates, interval, interval);
    }

    private void stopVanishWatcher() {
        if (vanishTask != null) {
            vanishTask.cancel();
            vanishTask = null;
        }
    }

    private void refreshVanishStates() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerTagData data = cache.get(player.getUniqueId());
            if (data == null) {
                continue;
            }
            boolean vanished = vanishHook.isVanished(player);
            if (data.isVanished() != vanished) {
                data.setVanished(vanished);
                requestNametagRefresh(player, TagRefreshReason.VISIBILITY_CHANGED);
            }
        }
    }

    private void scheduleRefresh(UUID playerId, TagRefreshReason reason) {
        if (!plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                requestNametagRefresh(player, reason);
            }
        });
    }

    private void closePlaceholderExpansion() {
        try {
            placeholderExpansion.close();
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to unregister the EnthusiaTags placeholder expansion: " + ex.getMessage());
        } finally {
            placeholderExpansion = () -> { };
        }
    }

    private void ensureConfigDefaults() {
        plugin.saveDefaultConfig();
        var config = plugin.getConfig();
        try (var stream = plugin.getResource("config.yml")) {
            if (stream == null) {
                return;
            }
            var defaults = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8));
            config.setDefaults(defaults);
            config.options().copyDefaults(true);
            plugin.saveConfig();
        } catch (Exception ignored) {
        }
    }
}
