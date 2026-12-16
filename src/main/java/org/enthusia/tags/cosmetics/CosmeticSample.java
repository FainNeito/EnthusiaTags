package org.enthusia.tags.cosmetics;

import java.util.Set;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.enthusia.tags.PrivatePreview;

/** No world emitters, projectile launches, temporary equipment or gameplay events. */
final class CosmeticSample {
    private static final Set<String> ORIGINALS = Set.of("join", "quit", "kill_message");
    private static final Pattern BARE_HEX = Pattern.compile("(?<![<&])#([a-fA-F0-9]{6})");
    private static final MiniMessage COLORS = MiniMessage.builder().tags(TagResolver.resolver(
        StandardTags.color(), StandardTags.decorations(), StandardTags.gradient(), StandardTags.rainbow(),
        StandardTags.font(), StandardTags.reset(), StandardTags.newline())).build();

    private CosmeticSample() {}

    static boolean supported(CosmeticDefinition effect) {
        if (effect == null) return false;
        return switch (effect.getType()) {
            case ORIGINAL -> ORIGINALS.contains(effect.getCategory());
            case KILL_MESSAGE, JOIN_MESSAGE, QUIT_MESSAGE -> effect.getMessage() != null && !effect.getMessage().isBlank();
            case KILL_ITEM_RAIN -> effect.getItem() != Material.AIR;
            case DEATH_TNT -> true;
            case KILL_PARTICLE, DEATH_PARTICLE, TRAIL_PARTICLE, TRAIL_SPIRAL, PROJECTILE_TRAIL ->
                effect.getParticle() != null && (effect.getParticle().getDataType() == Void.class
                    || effect.getParticle() == Particle.DRAGON_BREATH);
        };
    }

    static Component original(String category, String name) {
        Component player = Component.text(name);
        Component line = switch (category) {
            case "join" -> Component.translatable("multiplayer.player.joined", player).color(NamedTextColor.YELLOW);
            case "quit" -> Component.translatable("multiplayer.player.left", player).color(NamedTextColor.YELLOW);
            case "kill_message" -> Component.translatable("death.attack.player",
                Component.text(name.equalsIgnoreCase("Alex") ? "Steve" : "Alex"), player);
            default -> throw new IllegalArgumentException("No vanilla example for this category");
        };
        return Component.text("Vanilla example • Server formatting may differ.", NamedTextColor.GRAY)
            .append(Component.newline()).append(line);
    }

    static Component message(String example) {
        // RoseChat also accepts MiniMessage signs and bare hex codes directly against text.
        if (example.contains("<") || BARE_HEX.matcher(example).find()) {
            return COLORS.deserialize(BARE_HEX.matcher(example).replaceAll("<#$1>"));
        }
        return LegacyComponentSerializer.legacyAmpersand().deserialize(example);
    }

    static boolean play(JavaPlugin plugin, PrivatePreview samples, KothKillAnimations finishers,
                     Player player, CosmeticDefinition effect) {
        if (effect.getType() == CosmeticType.KILL_ITEM_RAIN && invalidItem(effect.getItem())) {
            player.sendMessage(Component.text("Preview unavailable for this item.", NamedTextColor.GRAY));
            return false;
        }
        samples.stop(player.getUniqueId());
        PrivatePreview.close(player);
        if (effect.getType() == CosmeticType.ORIGINAL) {
            player.sendMessage(original(effect.getCategory(), player.getName()));
            return true;
        }
        String line = CosmeticsService.messageExample(effect, player.getName());
        if (line != null) {
            player.sendMessage(message(line));
            return true;
        }
        return playVisual(plugin, samples, finishers, player, effect);
    }

    private static boolean invalidItem(Material item) {
        return item != null && (item.isAir() || !item.isItem());
    }

    private static boolean playVisual(JavaPlugin plugin, PrivatePreview samples, KothKillAnimations finishers,
                                      Player player, CosmeticDefinition effect) {
        Location eye = player.getEyeLocation();
        Location site = eye.clone().add(eye.getDirection().multiply(3)).subtract(0, 0.8, 0);
        if (KothKillAnimations.supports(effect)) {
            if (finishers.preview(player, site, effect)) return true;
            player.sendActionBar(Component.text("Preview busy. Try again in a moment.", NamedTextColor.GOLD));
            return false;
        }
        switch (effect.getType()) {
            case DEATH_TNT -> {
                player.spawnParticle(Particle.EXPLOSION, site.clone().add(0, .5, 0), 1);
                player.playSound(site, Sound.ENTITY_GENERIC_EXPLODE, .8f, 1.2f);
            }
            case KILL_ITEM_RAIN -> player.spawnParticle(Particle.ITEM, site.add(0, 1.2, 0),
                Math.clamp(effect.getCount(), 1, 64), .4, .4, .4, .05,
                new ItemStack(effect.getItem() == null ? Material.GOLD_NUGGET : effect.getItem()));
            case TRAIL_PARTICLE, TRAIL_SPIRAL, PROJECTILE_TRAIL ->
                playTrail(plugin, samples, player, effect, site);
            case DEATH_PARTICLE, KILL_PARTICLE -> burst(player, effect, site.add(0, 1, 0), 64);
            default -> throw new IllegalArgumentException("Unexpected sample type");
        }
        return true;
    }

    private static void playTrail(JavaPlugin plugin, PrivatePreview samples, Player player,
                                  CosmeticDefinition effect, Location site) {
        double yaw = Math.toRadians(site.getYaw());
        Vector across = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        samples.play(plugin, player, 16, frame -> {
            if (!player.hasPermission("enthusia.cosmetics.use") || player.getLocation().distanceSquared(site) > 100) return false;
            trailFrame(player, effect, site, across, frame);
            return true;
        });
    }

    static void trailFrame(Player player, CosmeticDefinition effect, Location site, Vector across, int frame) {
        if (effect.getType() == CosmeticType.TRAIL_SPIRAL) {
            double r = effect.getRadius() > 0 ? Math.min(1.5, effect.getRadius()) : .6;
            double angle = frame * .4;
            for (int sign : new int[]{-1, 1}) {
                var point = site.clone().add(sign * r * Math.cos(angle), 1, sign * r * Math.sin(angle));
                emit(player, effect.getParticle(), point, 1, 0, 0);
            }
        } else {
            double progress = frame / 15.0;
            double y = effect.getType() == CosmeticType.PROJECTILE_TRAIL ? 3.2 * progress * (1 - progress) : .15;
            var point = site.clone().add(across.clone().multiply(3 * (progress - .5))).add(0, y, 0);
            burst(player, effect, point, 8);
        }
    }

    private static void burst(Player viewer, CosmeticDefinition effect, Location site, int limit) {
        emit(viewer, effect.getParticle(), site, Math.clamp(effect.getCount(), 1, limit),
            bounded(effect.getSpread()), bounded(effect.getSpeed()));
    }

    private static double bounded(double v) {
        return Double.isFinite(v) ? Math.clamp(v, 0, 1.5) : 0;
    }

    private static void emit(Player player, Particle particle, Location site, int count, double spread, double speed) {
        if (particle == Particle.DRAGON_BREATH) {
            player.spawnParticle(particle, site, count, spread, spread, spread, speed, 1.0f);
        } else {
            player.spawnParticle(particle, site, count, spread, spread, spread, speed);
        }
    }
}
