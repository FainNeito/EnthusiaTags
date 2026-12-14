package org.enthusia.tags.cosmetics;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import net.kyori.adventure.text.Component;
import org.enthusia.tags.EnthusiaTagsPlugin;
import org.enthusia.tags.Messages;
import org.enthusia.tags.PerformanceMonitor;
import org.enthusia.tags.TagRegistry;
import org.enthusia.tags.TagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KothKillAnimationsTest {
    private final EnthusiaTagsPlugin plugin = mock(EnthusiaTagsPlugin.class);
    private final Server server = mock(Server.class);
    private final World world = mock(World.class);
    private final TagService tags = mock(TagService.class);
    private final TagRegistry registry = new TagRegistry();
    private final BukkitScheduler scheduler = mock(BukkitScheduler.class);
    private final BukkitTask timer = mock(BukkitTask.class);
    private final PlayerDeathEvent death = mock(PlayerDeathEvent.class);
    private final DamageSource damage = mock(DamageSource.class);
    private final List<Player> nearby = new ArrayList<>();
    private final List<Runnable> clocks = new ArrayList<>();
    private CosmeticsService service;
    private CosmeticsListener listener;
    private Player killer;
    private Player target;
    private Player observer;

    private Player player(double x) {
        Player p = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(p.getUniqueId()).thenReturn(id);
        when(p.isOnline()).thenReturn(true);
        when(p.canSee(any(Player.class))).thenReturn(true);
        when(p.hasPermission(anyString())).thenReturn(true);
        when(p.getWorld()).thenReturn(world);
        when(p.getLocation()).thenReturn(new Location(world, x, 70, 0));
        when(server.getPlayer(id)).thenReturn(p);
        return p;
    }

    @BeforeEach void setUp() {
        when(plugin.getName()).thenReturn("EnthusiaTags");
        when(plugin.namespace()).thenReturn("enthusiatags");
        when(plugin.getServer()).thenReturn(server);
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getTagService()).thenReturn(tags);
        when(tags.getPlugin()).thenReturn(plugin);
        when(tags.getRegistry()).thenReturn(registry);
        when(tags.canShowCosmetic(any(Player.class))).thenReturn(true);
        var config = new YamlConfiguration();
        config.set("koth-collection.enabled", true);
        when(plugin.getConfig()).thenReturn(config);
        var storage = mock(CosmeticsStorage.class);
        when(storage.setSelectionAsync(any(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));
        service = new CosmeticsService(plugin, mock(Messages.class), mock(PerformanceMonitor.class), storage);
        for (String id : List.of("kill", "death", "kill_message", "join", "quit")) {
            service.getCategories().put(id, new CosmeticsCategory(id, id, Material.PAPER));
        }
        service.loadKothCollection();
        listener = new CosmeticsListener(service, tags, null, null);
        when(server.getScheduler()).thenReturn(scheduler);
        when(scheduler.runTaskTimer(eq(plugin), any(Runnable.class), eq(1L), eq(1L))).thenAnswer(call -> {
            clocks.add(call.getArgument(1));
            return timer;
        });
        UUID worldId = UUID.randomUUID();
        when(world.getUID()).thenReturn(worldId);
        when(server.getWorld(worldId)).thenReturn(world);
        when(world.isChunkLoaded(0, 0)).thenReturn(true);
        when(world.getNearbyPlayers(any(Location.class), eq(16.0))).thenReturn(nearby);
        killer = player(1);
        target = player(0);
        observer = player(8);
        nearby.add(observer);
        when(death.getEntity()).thenReturn(target);
        when(target.getKiller()).thenReturn(killer);
        when(death.getDamageSource()).thenReturn(damage);
        when(damage.getCausingEntity()).thenReturn(killer);
    }

    private void select(String tag, String effect) {
        when(tags.canUseEarnedCosmetic(killer.getUniqueId(), registry.get(tag))).thenReturn(true);
        assertTrue(service.setSelection(killer, "kill", effect));
    }

    private static void count(Player player, Particle particle, int number) {
        verify(player, times(number)).spawnParticle(eq(particle), anyDouble(), anyDouble(), anyDouble(),
            eq(1), eq(0d), eq(0d), eq(0d), eq(0d), isNull(), eq(false));
    }

    @Test void privatePreviewRefusesOverlapAndReportsBusyWithoutDisplacingFrames() {
        when(killer.getName()).thenReturn("Winter");
        when(killer.getEyeLocation()).thenReturn(new Location(world, 1, 71.6, 0));
        assertTrue(service.previewKothCosmetic(killer, "koth_first_ascent", 0));
        assertFalse(service.previewKothCosmetic(killer, "koth_first_ascent", 0));
        verify(killer).sendActionBar(any(Component.class));
        assertEquals(1, clocks.size());
        for (int frame = 0; frame < 8; frame++) clocks.getFirst().run();
        assertTrue(service.previewKothCosmetic(killer, "koth_first_ascent", 0));
        verifyNoMoreInteractions(observer);
    }

    @Test void allNineRewardsCanBePreviewedPrivatelyWithoutAnEquippedChoice() {
        when(killer.getName()).thenReturn("Winter");
        when(killer.getEyeLocation()).thenReturn(new Location(world, 1, 71.6, 0));
        var bundles = List.of("koth_first_ascent", "koth_contender", "koth_veteran");
        for (String tag : bundles) {
            for (int effect = 0; effect < 3; effect++) {
                assertTrue(service.previewKothCosmetic(killer, tag, effect));
                if (effect == 0) {
                    int frames = tag.equals("koth_veteran") ? 10 : 8;
                    for (int frame = 0; frame < frames; frame++) clocks.getLast().run();
                }
            }
        }
        count(killer, Particle.SNOWFLAKE, 24);
        count(killer, Particle.FLAME, 24);
        count(killer, Particle.SQUID_INK, 20);
        verify(killer).spawnParticle(eq(Particle.SMALL_FLAME), any(Location.class), eq(14),
            anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(killer).spawnParticle(eq(Particle.WAX_ON), any(Location.class), eq(15),
            anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(killer, times(4)).sendMessage(any(Component.class));
        verifyNoMoreInteractions(observer);
        verify(world, never()).spawnParticle(any(), any(Location.class), anyInt(),
            anyDouble(), anyDouble(), anyDouble(), anyDouble());
        for (String category : List.of("kill", "death", "kill_message", "join", "quit")) {
            assertNull(service.getSelection(killer.getUniqueId(), category));
        }
        assertFalse(service.previewKothCosmetic(killer, "koth_sovereign_crown", 0));
    }

    @Test void allThreePlayerKillChoicesRunOnceInTheirExistingSlotAtTheOriginalSite() throws Exception {
        var event = CosmeticsListener.class.getMethod("onKothKill", PlayerDeathEvent.class).getAnnotation(EventHandler.class);
        assertEquals(EventPriority.MONITOR, event.priority());
        assertTrue(event.ignoreCancelled());
        assertNull(service.getSelection(killer.getUniqueId(), "kill"));
        assertFalse(service.setSelection(killer, "kill", "koth_ember_sigil"));
        assertFalse(service.setSelection(killer, "death", "koth_ember_sigil"));
        select("koth_first_ascent", "koth_rimefall");
        assertFalse(service.setSelection(killer, "kill", "koth_ember_sigil"));
        assertEquals("koth_rimefall", service.getSelection(killer.getUniqueId(), "kill"));
        listener.onDeath(death);
        assertTrue(clocks.isEmpty());
        listener.onKothKill(death);
        target.getLocation().setX(200);
        for (int i = 0; i < 8; i++) clocks.getFirst().run();
        count(observer, Particle.SNOWFLAKE, 24);
        count(killer, Particle.SNOWFLAKE, 24);
        verify(observer, atLeastOnce()).spawnParticle(eq(Particle.SNOWFLAKE), doubleThat(x -> Math.abs(x) <= 1),
            doubleThat(y -> y > 70 && y < 72), anyDouble(), eq(1), eq(0d), eq(0d), eq(0d), eq(0d), isNull(), eq(false));
        target.getLocation().setX(0);
        select("koth_contender", "koth_ember_sigil");
        assertTrue(service.setSelection(killer, "death", "koth_emberwake"));
        listener.onDeath(death);
        listener.onKothKill(death);
        for (int i = 0; i < 8; i++) clocks.get(1).run();
        count(observer, Particle.FLAME, 24);
        select("koth_veteran", "koth_black_banner");
        assertEquals("koth_emberwake", service.getSelection(killer.getUniqueId(), "death"));
        listener.onDeath(death);
        listener.onKothKill(death);
        for (int i = 0; i < 10; i++) clocks.get(2).run();
        count(observer, Particle.SQUID_INK, 20);
        verify(timer, times(3)).cancel();
        verify(world, never()).spawnParticle(any(), any(Location.class), anyInt(), anyDouble(), anyDouble(), anyDouble(), anyDouble());
    }

    @Test void customSlotsAndUnknownKindsKeepTheirOrdinaryBurst() {
        var ordinary = new CosmeticDefinition("custom", "Original", "kill", CosmeticType.KILL_PARTICLE,
            Material.PAPER, Particle.CLOUD, null, null, null, "ordinary", 3, .1, .2, 0);
        assertFalse(KothKillAnimations.supports(ordinary));
        assertFalse(KothKillAnimations.supports(new CosmeticDefinition("koth_rimefall", "Custom", "kill",
            CosmeticType.KILL_ITEM_RAIN, Material.PAPER, null, Material.PAPER, null, null, "ordinary", 3, .1, .2, 0)));
        service.getCosmetics().put("custom", ordinary);
        assertTrue(service.setSelection(killer, "kill", "custom"));
        listener.onDeath(death);
        listener.onKothKill(death);
        verify(world).spawnParticle(eq(Particle.CLOUD), any(Location.class), eq(3), eq(.1), eq(.1), eq(.1), eq(.2));
        assertTrue(clocks.isEmpty());
    }

    @Test void noEnvironmentalSelfHiddenCancelledOrUnownedAnimations() {
        listener.onKothKill(death);
        select("koth_contender", "koth_ember_sigil");
        when(death.isCancelled()).thenReturn(true);
        listener.onKothKill(death);
        when(death.isCancelled()).thenReturn(false);
        when(damage.getCausingEntity()).thenReturn(null, observer, killer);
        listener.onKothKill(death);
        listener.onKothKill(death);
        when(target.getKiller()).thenReturn(target, null, killer);
        listener.onKothKill(death);
        listener.onKothKill(death);
        when(tags.canShowCosmetic(target)).thenReturn(false);
        listener.onKothKill(death);
        when(tags.canShowCosmetic(target)).thenReturn(true);
        when(tags.canShowCosmetic(killer)).thenReturn(false);
        listener.onKothKill(death);
        when(tags.canShowCosmetic(killer)).thenReturn(true);
        when(tags.canUseEarnedCosmetic(killer.getUniqueId(), registry.get("koth_contender"))).thenReturn(false);
        listener.onKothKill(death);
        assertTrue(clocks.isEmpty());
    }

    @Test void oneSharedTimerAndFixedSceneAndViewerBudgets() {
        select("koth_first_ascent", "koth_rimefall");
        for (int i = 0; i < 15; i++) nearby.add(player(2));
        for (int i = 0; i < 6; i++) listener.onKothKill(death);
        assertEquals(1, clocks.size());
        clocks.getFirst().run();
        count(killer, Particle.SNOWFLAKE, 12);
        count(nearby.get(10), Particle.SNOWFLAKE, 12);
        count(nearby.get(11), Particle.SNOWFLAKE, 0);
        service.disable();
        verify(timer).cancel();
    }

    @Test void repeatedStopsRetireEachTimerOnlyOnceAndTheNextKillStartsFresh() {
        select("koth_first_ascent", "koth_rimefall");
        listener.onKothKill(death);
        service.unloadPlayer(target);
        service.unloadPlayer(target);
        verify(timer).cancel();
        listener.onKothKill(death);
        assertEquals(2, clocks.size());
        clocks.getLast().run();
        count(observer, Particle.SNOWFLAKE, 3);
        service.unloadPlayer(target);
        verify(timer, times(2)).cancel();
    }

    @Test void recheckViewerRangeVisibilityAndOwnershipOnEveryFrame() {
        select("koth_veteran", "koth_black_banner");
        Player hidden = player(4);
        Player far = player(17);
        when(hidden.canSee(target)).thenReturn(false);
        nearby.addAll(List.of(hidden, far));
        listener.onKothKill(death);
        Runnable next = clocks.getFirst();
        next.run();
        when(observer.canSee(killer)).thenReturn(false);
        next.run();
        when(observer.canSee(killer)).thenReturn(true);
        observer.getLocation().setX(17);
        next.run();
        when(tags.canUseEarnedCosmetic(killer.getUniqueId(), registry.get("koth_veteran"))).thenReturn(false);
        next.run();
        count(killer, Particle.SQUID_INK, 6);
        count(hidden, Particle.SQUID_INK, 0);
        count(far, Particle.SQUID_INK, 0);
        count(observer, Particle.SQUID_INK, 2);
        verify(timer).cancel();
    }

    @Test void stopWhenParticipantHidesLeavesDeselectsOrWorldDisappears() {
        select("koth_first_ascent", "koth_rimefall");
        listener.onKothKill(death);
        when(world.isChunkLoaded(0, 0)).thenReturn(false);
        clocks.getFirst().run();
        when(world.isChunkLoaded(0, 0)).thenReturn(true);
        listener.onKothKill(death);
        when(tags.canShowCosmetic(target)).thenReturn(false);
        clocks.get(1).run();
        when(tags.canShowCosmetic(target)).thenReturn(true);
        listener.onKothKill(death);
        assertTrue(service.setSelection(killer, "kill", null));
        clocks.get(2).run();
        select("koth_first_ascent", "koth_rimefall");
        listener.onKothKill(death);
        service.unloadPlayer(target);
        listener.onKothKill(death);
        UUID id = world.getUID();
        when(server.getWorld(id)).thenReturn(null);
        clocks.get(4).run();
        verify(timer, times(5)).cancel();
        count(observer, Particle.SNOWFLAKE, 0);
    }
}
