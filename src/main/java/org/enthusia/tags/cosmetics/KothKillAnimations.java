package org.enthusia.tags.cosmetics;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Single short-lived main-thread timer. No live player handles, entities or chunk tickets. */
final class KothKillAnimations {
    private static final org.bukkit.Particle.DustOptions CRIMSON = new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(0xff0921),1.45f);
    private static final org.bukkit.Particle.DustOptions GOLD = new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(0xffc325),1.15f);
    private static final int MAX_SCENES = 4;
    private static final int MAX_VIEWERS = 12;
    private static final int RANGE = 16;

    // Interleave two three-point fans into six icy rays; fan outward then fall.
    static final List<List<Point>> SHATTER = java.util.stream.IntStream.range(0, 8).mapToObj(i -> {
        double t = (i / 2 + 1) / 4.0;
        double r = 0.16 + 0.78 * t;
        double y = 0.73 + 2.8 * t * (1 - t) - 0.46 * t;
        double a = (i % 2) * Math.PI / 3;
        return List.of(Point.polar(a, r, y), Point.polar(a + Math.PI * 2 / 3, r, y),
            Point.polar(a + Math.PI * 4 / 3, r, y));
    }).toList();

    // Trace a ground-level ring in four beats, then lift three converging sparks.
    static final List<List<Point>> SIGIL = java.util.stream.IntStream.range(0, 8).mapToObj(i -> {
        double rise = Math.max(0, i - 3) / 4.0;
        double a = Math.min(i, 3) * Math.PI / 6;
        double r = 0.74 - 0.50 * rise;
        double y = 0.14 + 1.16 * rise;
        return List.of(Point.polar(a, r, y), Point.polar(a + Math.PI * 2 / 3, r, y),
            Point.polar(a + Math.PI * 4 / 3, r, y));
    }).toList();

    // Two tapering, opposite ribbons coil up and fold in at the top.
    static final List<List<Point>> HELIX = java.util.stream.IntStream.range(0, 10).mapToObj(i -> {
        double t = i / 9.0;
        double a = t * Math.PI * 1.5;
        double r = 0.58 - 0.49 * t * t;
        double y = 0.22 + 1.68 * t;
        return List.of(Point.polar(a, r, y), Point.polar(a + Math.PI, r, y));
    }).toList();

    // Frames are immutable and shared between live kills and private previews.
    static final List<List<Point>> VOLCANO = java.util.stream.IntStream.range(0,14).mapToObj(i -> {
        double t = i / 13.0;
        return java.util.stream.IntStream.range(0,6).mapToObj(j -> Point.polar(
            j * Math.PI / 3 + i * .04, .1 + t * .8, .12 + (5 + j % 3) * t * (1-t))).toList();
    }).toList();
    static final List<List<Point>> SLASH = java.util.stream.IntStream.range(0,16).mapToObj(i ->
        java.util.stream.IntStream.range(0,5).mapToObj(j -> {
            double t = ((i % 8) * 5 + j) / 39.0;
            return new Point((i<8?1:-1)*(1.88*t-.94),2.2-t*1.97,-.45*Math.sin(t*Math.PI));
        }).toList()).toList();
    static final List<List<Point>> VICTORY = java.util.stream.IntStream.range(0,37).mapToObj(i -> {
        double r=i<6?.2+i*.15:i<26?.8-(i-6)*.024:.95-(i-26)*.085;
        return java.util.stream.IntStream.range(0,12).mapToObj(j -> {
            double angle=j*Math.PI/6+i*.24;
            return Point.polar(angle,r,i<6||i>=26?.1:.25+(i-6)*.1+.16*Math.cos(angle));
        }).toList();
    }).toList();

    private final JavaPlugin plugin;
    private final Eligibility eligibility;
    private final List<Scene> active = new ArrayList<>();
    private Optional<BukkitTask> task = Optional.empty();

    @FunctionalInterface
    interface Eligibility {
        boolean allows(Player killer, Player victim, CosmeticDefinition effect);
    }

    KothKillAnimations(JavaPlugin plugin, Eligibility eligibility) {
        this.plugin = plugin;
        this.eligibility = eligibility;
    }

    private static List<List<Point>> motion(CosmeticDefinition effect) {
        if (effect.getType() != CosmeticType.KILL_PARTICLE) return List.of();
        return switch (effect.getId()) {
            case "koth_volcanic" -> VOLCANO;
            case "koth_crimson_slash" -> SLASH;
            case "koth_golden_victory" -> VICTORY;
            case "koth_rimefall" -> SHATTER;
            case "koth_ember_sigil" -> SIGIL;
            case "koth_black_banner" -> HELIX;
            default -> DuelKillMotions.frames(effect.getId());
        };
    }

    static boolean supports(CosmeticDefinition effect) {
        return !motion(effect).isEmpty();
    }

    void start(Player killer, Player victim, CosmeticDefinition effect) {
        if (active.stream().filter(scene -> scene.victim != null).count() >= MAX_SCENES || !plugin.isEnabled()) return;
        List<List<Point>> motion = motion(effect);
        if (motion.isEmpty()) return;
        Location site = victim.getLocation().clone();
        World world = site.getWorld();
        if (killer.getWorld() != world || !loaded(world, site)) return;
        List<UUID> viewers = audience(world, site, killer, victim);
        if (viewers.isEmpty()) return;
        enqueue(new Scene(site, killer.getUniqueId(), victim.getUniqueId(), viewers, effect, motion));
    }

    boolean preview(Player player, Location site, CosmeticDefinition effect) {
        UUID id = player.getUniqueId();
        if (active.stream().filter(scene -> scene.victim == null).count() >= MAX_SCENES
            || !plugin.isEnabled() || !loaded(site.getWorld(), site)
            || active.stream().anyMatch(scene -> scene.victim == null && scene.killer.equals(id))) return false;
        List<List<Point>> frames = motion(effect);
        if (frames.isEmpty()) return false;
        enqueue(new Scene(site, id, null, List.of(id), effect, frames));
        return true;
    }

    private void enqueue(Scene scene) {
        active.add(scene);
        if (task.isEmpty()) {
            task = Optional.of(plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L));
        }
    }

    private static List<UUID> audience(World world, Location site, Player killer, Player victim) {
        var viewers = new LinkedHashSet<UUID>();
        if (visible(killer, killer, victim, site)) viewers.add(killer.getUniqueId());
        for (Player viewer : world.getNearbyPlayers(site, RANGE)) {
            if (viewers.size() >= MAX_VIEWERS) break;
            if (visible(viewer, killer, victim, site)) viewers.add(viewer.getUniqueId());
        }
        return List.copyOf(viewers);
    }

    void stop() {
        task.ifPresent(BukkitTask::cancel);
        task = Optional.empty();
        active.clear();
    }

    void forget(UUID player) {
        active.removeIf(scene -> scene.killer.equals(player) || player.equals(scene.victim));
        if (active.isEmpty()) stop();
    }

    private void tick() {
        if (!plugin.isEnabled()) {
            stop();
            return;
        }
        active.removeIf(scene -> !scene.advance());
        if (active.isEmpty()) stop();
    }

    private static boolean loaded(World world, Location site) {
        return world != null && world.isChunkLoaded(site.getBlockX() >> 4, site.getBlockZ() >> 4);
    }

    private static boolean visible(Player viewer, Player killer, Player victim, Location site) {
        return viewer != null && viewer.isOnline() && viewer.getWorld() == site.getWorld()
            && viewer.getLocation().distanceSquared(site) <= RANGE * RANGE
            && (viewer == killer || viewer.canSee(killer)) && (viewer == victim || viewer.canSee(victim));
    }

    private final class Scene {
        private final Location site;
        private final UUID worldId;
        private final UUID killer;
        private final UUID victim;
        private final List<UUID> viewers;
        private final CosmeticDefinition effect;
        private final List<List<Point>> frames;
        private int frame;

        private Scene(Location site, UUID killer, UUID victim, List<UUID> viewers,
                      CosmeticDefinition effect, List<List<Point>> frames) {
            this.site = site;
            this.worldId = site.getWorld().getUID();
            this.killer = killer;
            this.victim = victim;
            this.viewers = viewers;
            this.effect = effect;
            this.frames = frames;
        }

        private boolean participantsEligible(World world, Player attacker, Player defeated) {
            return attacker != null && defeated != null && attacker.isOnline() && defeated.isOnline()
                && attacker.getWorld() == world && defeated.getWorld() == world
                && eligibility.allows(attacker, defeated, effect);
        }

        private boolean advance() {
            var server = plugin.getServer();
            World world = server.getWorld(worldId);
            if (!loaded(world, site) || world != site.getWorld()) return false;
            Player attacker = server.getPlayer(killer);
            Player defeated = victim == null ? attacker : server.getPlayer(victim);
            if (victim != null && !participantsEligible(world, attacker, defeated)) return false;
            boolean sent = false;
            for (UUID viewerId : viewers) {
                Player viewer = server.getPlayer(viewerId);
                if (!visible(viewer, attacker, defeated, site)) continue;
                DuelKillMotions.Look look = DuelKillMotions.look(effect.getId());
                if (look != null) {
                    DuelKillMotions.draw(viewer, site, frames, frame, look);
                    sent = true;
                    continue;
                }
                for (Point p : frames.get(frame)) {
                    if (frames==SLASH || frames==VICTORY) {
                        var dust = frames==SLASH ? CRIMSON : GOLD;
                        double angle = Math.toRadians(viewer.getLocation().getYaw());
                        double x=frames==SLASH?p.x*Math.cos(angle)-p.z*Math.sin(angle):p.x;
                        double z=frames==SLASH?p.x*Math.sin(angle)+p.z*Math.cos(angle):p.z;
                        viewer.spawnParticle(org.bukkit.Particle.DUST,site.getX()+x,site.getY()+p.y,
                            site.getZ()+z,1,0,0,0,0,dust,false);
                        continue;
                    }
                    viewer.spawnParticle(effect.getParticle(), site.getX() + p.x, site.getY() + p.y,
                        site.getZ() + p.z, 1, 0, 0, 0, 0, null, false);
                }
                if (frames==VOLCANO && frame==0) {
                    viewer.spawnParticle(org.bukkit.Particle.BLOCK,site.clone().add(0,.35,0),35,.3,.2,.3,.2,
                        org.bukkit.Material.DEEPSLATE.createBlockData());
                    viewer.spawnParticle(org.bukkit.Particle.LAVA,site.clone().add(0,.12,0),8,.26,.08,.26,0);
                }
                if (frames==SLASH && frame==15 || frames==VICTORY && (frame==24 || frame==36)) {
                    viewer.spawnParticle(org.bukkit.Particle.FIREWORK,site.clone().add(0,frame==24?2.1:1,0),18,.28,.2,.28,.08);
                }
                sent = true;
            }
            frame++;
            return sent && frame < frames.size();
        }
    }

    record Point(double x, double y, double z) {
        static Point polar(double angle, double radius, double y) {
            return new Point(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
        }
    }
}
