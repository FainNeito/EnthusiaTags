package org.enthusia.tags.cosmetics;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.enthusia.tags.cosmetics.KothKillAnimations.Point;

import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/** Kill animations for the Duels collection. Frames are immutable and shared; at most 12 dust points per tick. */
final class DuelKillMotions {
    /** Accent particles burst once, on the given frame. */
    record Look(Particle.DustOptions dust, Particle accent, int accentFrame, double accentHeight, boolean facesViewer) { }

    private record Motion(List<List<Point>> frames, Look look) { }

    private static final Map<String, Motion> MOTIONS = Map.of(
        "duels_thunderclap", new Motion(thunderclap(), look(0xFFF27A, 1.3f, Particle.ELECTRIC_SPARK, 5, .15, true)),
        "duels_claw_marks", new Motion(clawMarks(), look(0xFF5A1F, 1.4f, Particle.CRIT, 11, 1.0, true)),
        "duels_shatterpoint", new Motion(shatterpoint(), look(0x9FE8FF, 1.1f, Particle.END_ROD, 10, 1.0, false)),
        "duels_champions_crown", new Motion(crown(), look(0xFFCF1F, 1.1f, Particle.FIREWORK, 27, 2.4, false)),
        "duels_ascension", new Motion(ascension(), look(0xFFF6E0, 1.2f, Particle.FIREWORK, 35, 2.6, false)),
        "duels_last_banner", new Motion(banner(), look(0xC0261D, 1.3f, Particle.CRIT, 7, 1.9, true)));

    private DuelKillMotions() { }

    static List<List<Point>> frames(String effectId) {
        Motion motion = MOTIONS.get(effectId);
        return motion == null ? List.of() : motion.frames();
    }

    static Look look(String effectId) {
        Motion motion = MOTIONS.get(effectId);
        return motion == null ? null : motion.look();
    }

    static void draw(Player viewer, Location site, List<List<Point>> frames, int frame, Look look) {
        double angle = look.facesViewer() ? Math.toRadians(viewer.getLocation().getYaw()) : 0;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (Point p : frames.get(frame)) {
            viewer.spawnParticle(Particle.DUST, site.getX() + p.x() * cos - p.z() * sin, site.getY() + p.y(),
                site.getZ() + p.x() * sin + p.z() * cos, 1, 0, 0, 0, 0, look.dust(), false);
        }
        if (frame == look.accentFrame()) {
            viewer.spawnParticle(look.accent(), site.getX(), site.getY() + look.accentHeight(), site.getZ(),
                12, .3, .2, .3, .08, null, false);
        }
    }

    private static Look look(int rgb, float size, Particle accent, int frame, double height, boolean facesViewer) {
        return new Look(new Particle.DustOptions(Color.fromRGB(rgb), size), accent, frame, height, facesViewer);
    }

    private static List<List<Point>> film(int frames, IntFunction<List<Point>> draw) {
        return IntStream.range(0, frames).mapToObj(draw).toList();
    }

    private static List<Point> ring(int points, double turn, double radius, double y) {
        return IntStream.range(0, points).mapToObj(j -> Point.polar(turn + j * 2 * Math.PI / points, radius, y)).toList();
    }

    /** A jagged bolt drops in six beats, then its shock ring runs out along the ground. */
    private static List<List<Point>> thunderclap() {
        double[] bend = {0, .34, -.22, .28, -.30, .12, 0};
        return film(14, i -> i < 6
            ? IntStream.range(0, 8).mapToObj(j -> {
                double t = j / 8.0;
                return new Point(bend[i] + (bend[i + 1] - bend[i]) * t, 3.4 - (i + t) * 3.3 / 6, 0);
            }).toList()
            : ring(12, i * .13, .2 + (i - 5) * .2, .1));
    }

    /** Four parallel curved cuts torn from shoulder to hip. */
    private static List<List<Point>> clawMarks() {
        return film(12, i -> IntStream.range(0, 12).mapToObj(j -> {
            double t = (i + j / 4 / 3.0) / 12;
            double offset = (j % 4 - 1.5) * .3;
            return new Point(.85 - 1.7 * t + offset, 2.0 - 1.7 * t + offset * .45, -.35 * Math.sin(t * Math.PI));
        }).toList());
    }

    /** Shards draw in to one point, hang, then burst. */
    private static List<List<Point>> shatterpoint() {
        return film(20, i -> {
            double radius = i < 8 ? 1.3 - i * .15 : i < 11 ? .1 : (i - 10) * .16;
            return IntStream.range(0, 12).mapToObj(j -> {
                double height = 1 - 2 * (j + .5) / 12;
                double flat = Math.sqrt(1 - height * height) * radius;
                double fall = i < 11 ? 0 : (i - 10) * (i - 10) * .008;
                return Point.polar(j * 2.399963, flat, Math.max(.05, 1.0 + height * radius - fall));
            }).toList();
        });
    }

    /** A five-pointed crown rises off the ground, turning, and settles above the fallen player. */
    private static List<List<Point>> crown() {
        return film(30, i -> {
            double lift = 2.1 * Math.sin(Math.min(1, i / 20.0) * Math.PI / 2);
            return IntStream.range(0, 10).mapToObj(j ->
                Point.polar(j * Math.PI / 5 + i * .1, .55, lift + (j % 2 == 0 ? .42 : .08))).toList();
        });
    }

    /** Two ribbons spiral up into a widening halo. */
    private static List<List<Point>> ascension() {
        return film(38, i -> {
            if (i >= 26) return ring(12, i * .1, .35 + (i - 26) * .05, 2.6);
            return IntStream.range(0, 6).mapToObj(j -> {
                double t = Math.min(1, (i + j / 2 / 3.0) / 26);
                return Point.polar(j % 2 * Math.PI + t * Math.PI * 5, .75 - .4 * t, .1 + 2.5 * t);
            }).toList();
        });
    }

    /** A pole is planted, then a torn banner unrolls and ripples. */
    private static List<List<Point>> banner() {
        return film(30, i -> {
            if (i < 8) return IntStream.range(0, 6).mapToObj(j -> new Point(-.5, (i + j / 6.0) * 2.5 / 8, 0)).toList();
            double open = Math.min(1, (i - 7) / 7.0);
            return IntStream.range(0, 12).mapToObj(j -> {
                double along = (j % 4 + 1) / 4.0 * open;
                double ripple = Math.sin(along * 4 - i * .55) * .13 * along;
                return new Point(-.5 + along * 1.15, 2.4 - j / 4 * .36 + ripple * .6, ripple);
            }).toList();
        });
    }
}
