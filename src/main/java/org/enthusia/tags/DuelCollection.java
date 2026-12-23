package org.enthusia.tags;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.enthusia.tags.advancements.domain.ProviderRewardEvidence;
import org.enthusia.tags.cosmetics.CosmeticDefinition;
import org.enthusia.tags.cosmetics.CosmeticType;
import org.enthusia.tags.rewards.RewardAction;
import org.enthusia.tags.rewards.RewardActionType;
import org.enthusia.tags.rewards.RewardCriterion;
import org.enthusia.tags.rewards.RewardCriterionType;
import org.enthusia.tags.rewards.RewardDefinition;
import org.enthusia.tags.rewards.RewardSourceType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One title for each harder Warzone Duels milestone. WarzoneDuels supplies the evidence, the normal reward ledger pays
 * the title, and owning the title unlocks its effects. Nothing is granted or equipped automatically.
 */
public final class DuelCollection {
    private static final String PREFIX = "duels_";
    private static final int ART_FRAMES = 16;
    private static final int FIRST_GLYPH = 0xE000;

    private record Entry(String milestone, String title, String goal, Material icon, String gradient,
                         List<CosmeticDefinition> effects) {
        String id() { return PREFIX + key(title); }
    }

    /** The name keeps the player's own prefix and colours. */
    private static final String NAME = "&r{prefix}{player}";

    private static final List<Entry> ENTRIES = List.of(
        new Entry("quickdraw", "Quickdraw", "Win a 1v1 within 30 seconds", Material.CROSSBOW, "#fff27a:#ffffff:#ffb52e",
            List.of(finisher("thunderclap", "&#FFF27AThunderclap", Material.LIGHTNING_ROD, Particle.ELECTRIC_SPARK),
                killMessage("quickdraw", "&#FFF27AQuickdraw", "&#FFF27A{killer} &7outdrew &#FFF27A{victim}"))),
        new Entry("untouched", "Untouched", "Win a 1v1 without taking damage", Material.FEATHER, "#d8f6ff:#ffffff:#8fd3f0",
            List.of(killMessage("untouched", "&#D8F6FFNot a Scratch", "&#D8F6FF{killer} &7took no damage beating &#D8F6FF{victim}"),
                join("untouched", "&#D8F6FFSpotless Entrance", fade("#FFFFFF", "#6FC8EE", "✦ ") + NAME + fade("#D8F6FF", "#8FD3F0", " walked in ") + bold("#FFFFFF", "#6FC8EE", "without a scratch.")))),
        new Entry("last_standing", "Last Standing", "Win a team duel alone against two or more", Material.WHITE_BANNER, "#ff8f82:#ffe1dc:#c0261d",
            List.of(finisher("last_banner", "&#CF4135Last Banner", Material.RED_BANNER, Particle.CRIT),
                killMessage("last_standing", "&#FF8F82Against the Odds", "&#FF8F82{killer} &7stood their ground and dropped &#FF8F82{victim}"))),
        new Entry("known_threat", "Known Threat", "Defeat 10 different opponents", Material.PLAYER_HEAD, "#ffb347:#ffe2b0:#e0761c",
            List.of(killMessage("known_threat", "&#FFB347Crossed Off", "&#FFB347{killer} &7crossed &#FFB347{victim} &7off the list"))),
        new Entry("nobody_left", "Apex", "Defeat 50 different opponents", Material.WITHER_SKELETON_SKULL, "#c79bff:#f3e6ff:#7a3fd1",
            List.of(join("apex", "&#C79BFFThe Pit Goes Quiet", fade("#E9D8FF", "#A45CFF", "☠ ") + NAME + fade("#E9D8FF", "#C79BFF", " is here. ") + bold("#E3B5FF", "#8A3FE0", "The pit goes quiet.")),
                quit("apex", "&#C79BFFSafe for Now", fade("#E9D8FF", "#A45CFF", "☠ ") + NAME + fade("#E9D8FF", "#C79BFF", " slips into the dark. ") + bold("#E3B5FF", "#8A3FE0", "Safe... for now.")),
                death("apex", "&#C79BFFRoyal Smoke", Material.DRAGON_BREATH, Particle.WITCH))),
        new Entry("world_tour", "Drifter", "Win on 3 different arena maps", Material.FILLED_MAP, "#b6d7a8:#f2ffe9:#6fa85a",
            List.of(trail("drifter", "&#B6D7A8Road Dust", Material.BRUSH, Particle.WHITE_ASH),
                quit("drifter", "&#B6D7A8Next Arena", fade("#F2FFE9", "#8FCB6F", "☁ ") + NAME + fade("#DDEFD5", "#B6D7A8", " drifts off to ") + bold("#D3F0B0", "#6FA85A", "the next arena.")))),
        new Entry("better_together", "Wingman", "Win 10 2v2 duels", Material.SHIELD, "#6fc3ff:#e2f4ff:#2c83d6",
            List.of(projectile("wingman", "&#6FC3FFCover Fire", Material.SPECTRAL_ARROW, Particle.END_ROD),
                join("wingman", "&#6FC3FFGot Your Back", fade("#E2F4FF", "#4FA8F0", "» ") + NAME + fade("#D5EDFF", "#8CCBFF", " swoops in. ") + bold("#A9DBFF", "#3F9BF0", "Got your back!")))),
        new Entry("war_band", "War Band", "Win 10 3v3 duels", Material.GOAT_HORN, "#ff9a4d:#ffe8c9:#b3471a",
            List.of(join("war_band", "&#FF9A4DWar Horn", fade("#FFE1C4", "#FF9A4D", "♪ ") + NAME + fade("#FFE1C4", "#FFB87A", " answers the ") + bold("#FFC27A", "#F0602A", "WAR HORN!")),
                quit("war_band", "&#FF9A4DBreaking Camp", fade("#FFE1C4", "#FF9A4D", "♪ ") + NAME + fade("#FFE1C4", "#FFB87A", " breaks camp. ") + bold("#FFC27A", "#F0602A", "March on!")))),
        new Entry("nine_lives", "Nine Lives", "Win 9 1v1s with under two hearts", Material.TOTEM_OF_UNDYING, "#8dffb0:#f0fff4:#2fb866",
            List.of(death("nine_lives", "&#8DFFB0Slipped Away", Material.SOUL_TORCH, Particle.SOUL),
                killMessage("nine_lives", "&#8DFFB0Spent Life", "&#8DFFB0{killer} &7spent a life to finish &#8DFFB0{victim}"))),
        new Entry("untamed", "Untamed", "Reach a win streak of 10", Material.BLAZE_POWDER, "#ff5a1f:#ffd37a:#c0261d",
            List.of(finisher("claw_marks", "&#FF5A1FClaw Marks", Material.IRON_HOE, Particle.CRIT),
                quit("untamed", "&#FF5A1FOff the Leash", fade("#FFE45C", "#FF5A1F", "⚡ ") + NAME + fade("#FFD9C4", "#FF9A6B", " slips the leash and ") + bold("#FFD23D", "#F0401A", "runs wild!")))),
        new Entry("unbroken", "Unbroken", "Reach a win streak of 20", Material.NETHER_STAR, "#9fe8ff:#ffffff:#4b8dff",
            List.of(finisher("shatterpoint", "&#9FE8FFShatterpoint", Material.AMETHYST_SHARD, Particle.END_ROD),
                killMessage("unbroken", "&#9FE8FFStill Unbroken", "&#9FE8FF{killer} &7stayed unbroken against &#9FE8FF{victim}"))),
        new Entry("pit_champion", "Pit Champion", "Win 150 duels", Material.GOLDEN_HELMET, "#ffcf1f:#fff6e0:#ff9d00",
            List.of(finisher("champions_crown", "&#FFCF1FChampion's Crown", Material.GOLDEN_HELMET, Particle.FIREWORK),
                join("pit_champion", "&#FFCF1FChampion's Walk", bold("#FFF6A8", "#FFB31F", "★ Make way! ") + NAME + fade("#FFF6E0", "#FFCF1F", " takes the ") + bold("#FFE766", "#FF9D00", "champion's walk.")))),
        new Entry("eternal_champion", "Eternal Champion", "Win 300 duels", Material.BEACON, "#ffcf1f:#ff8f82:#c79bff:#6fc3ff:#ffcf1f",
            List.of(finisher("ascension", "&#FFF6E0Ascension", Material.BEACON, Particle.FIREWORK),
                killMessage("eternal", "&#FFCF1FWritten in Stone", "&#FFCF1F{killer} &7added a new name to the stone: &#FFCF1F{victim}"),
                join("eternal", "&#FFCF1FThe Legend Returns", bold("#FF7A7A", "#FFD83D", "♛ ALL RISE! ") + NAME + bold("#7CFF9A", "#5CC8FF", " HAS ") + bold("#5CC8FF", "#D07BFF", "RETURNED ♛")),
                quit("eternal", "&#FFCF1FThe Legend Rests", bold("#FF7A7A", "#FFD83D", "♛ ") + NAME + fade("#FFF6E0", "#FFE28A", " leaves the throne. ") + bold("#7CFF9A", "#D07BFF", "The record stands. ♛")))));

    private static final List<KothCollection.Bundle> PLAIN = ENTRIES.stream().map(entry -> bundle(entry, false)).toList();
    private static final List<KothCollection.Bundle> ART = ENTRIES.stream().map(entry -> bundle(entry, true)).toList();

    private DuelCollection() { }

    public static boolean owns(String id) { return id != null && id.startsWith(PREFIX); }

    private static String key(String title) { return title.toLowerCase(java.util.Locale.ROOT).replace(' ', '_'); }

    private static KothCollection.Bundle bundle(Entry entry, boolean art) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Source: &fWarzone Duels");
        lore.add("&b" + entry.goal());
        lore.add("&7Also unlocks:");
        entry.effects().forEach(effect -> lore.add("&8- &r" + effect.getName()));
        lore.add("&7Claim: &f/rewards &7> Advancements");
        String moving = "<gradient:" + entry.gradient() + ":{phase}>" + entry.title() + "</gradient>";
        EquippedTagAnimation animation = art ? artwork(entry) : EquippedTagAnimation.from(moving);
        String still = art ? animation.template() : moving.replace(":{phase}", "");
        return new KothCollection.Bundle(
            new TagDefinition(entry.id(), still, still, entry.icon(), lore, null, animation), entry.title(), entry.effects());
    }

    /** Only clients whose pack has the matching language entry draw the glyph. Everyone else reads the title. */
    private static EquippedTagAnimation artwork(Entry entry) {
        String key = key(entry.title());
        String colour = entry.gradient().substring(0, 7);
        List<String> frames = new ArrayList<>();
        for (int i = 0; i < ART_FRAMES; i++) {
            String frame = "<!italic><!bold><" + colour + "><lang_or:duels.title." + key + ":\"" + entry.title()
                + "\":\"<white><font:duels:" + key + ">" + (char) (FIRST_GLYPH + i) + "</font></white>\"></" + colour
                + "></!bold></!italic>";
            // Held for two 50 ms steps, so a full loop takes 1.6 seconds.
            frames.add(frame);
            frames.add(frame);
        }
        return new EquippedTagAnimation(frames.getFirst(), false, frames);
    }

    /** All or nothing, and never over an administrator's own tag or effect. */
    public static boolean install(TagRegistry registry, Set<String> categories, Map<String, CosmeticDefinition> cosmetics,
                                  Map<String, KothCollection.Bundle> requirements, boolean packFonts) {
        List<KothCollection.Bundle> bundles = packFonts ? ART : PLAIN;
        for (KothCollection.Bundle bundle : bundles) {
            if (taken(registry, bundle.tag().getId())) return false;
            for (CosmeticDefinition effect : bundle.effects()) {
                if (!categories.contains(effect.getCategory()) || cosmetics.containsKey(effect.getId())) return false;
            }
        }
        for (KothCollection.Bundle bundle : bundles) {
            registry.register(bundle.tag());
            for (CosmeticDefinition effect : bundle.effects()) {
                cosmetics.put(effect.getId(), effect);
                requirements.put(effect.getId(), bundle);
            }
        }
        return true;
    }

    public static void unregister(TagRegistry registry) {
        for (Entry entry : ENTRIES) {
            if (ours(registry.get(entry.id()))) registry.unregister(entry.id());
        }
    }

    private static boolean taken(TagRegistry registry, String id) {
        TagDefinition existing = registry.get(id);
        return existing != null && !ours(existing);
    }

    private static boolean ours(TagDefinition tag) {
        return tag != null && java.util.stream.Stream.concat(PLAIN.stream(), ART.stream()).anyMatch(bundle -> bundle.tag() == tag);
    }

    /** Claim cards in the existing Warzone Duels reward list. None while any title ID belongs to an administrator. */
    public static List<RewardDefinition> rewards(TagRegistry registry) {
        if (ENTRIES.stream().anyMatch(entry -> taken(registry, entry.id()))) return List.of();
        return ENTRIES.stream().map(entry -> new RewardDefinition(
            "adv_warzone_" + entry.milestone(), "&#FFCF1F" + entry.title(),
            List.of("&7" + entry.goal() + ".", "&7Unlocks the &f" + entry.title() + " &7title and its effects."), entry.icon(),
            List.of(new RewardCriterion(RewardCriterionType.CUSTOM_COUNTER, RewardSourceType.CUSTOM_COUNTER, 1, null, null, null,
                ProviderRewardEvidence.counterKey("warzone_duels/" + entry.milestone()), 0, entry.goal(), true)),
            List.of(new RewardAction("title", RewardActionType.TAG, entry.id(), 0, entry.title() + " title", null, 0, null, List.of(), true)),
            "advancements")).toList();
    }

    private static String fade(String from, String to, String text) { return blend(from, to, text, ""); }

    private static String bold(String from, String to, String text) { return blend(from, to, text, "&l"); }

    /** One colour code per visible letter, which every chat path here already understands. */
    private static String blend(String from, String to, String text, String style) {
        int start = Integer.parseInt(from.substring(1), 16);
        int end = Integer.parseInt(to.substring(1), 16);
        StringBuilder out = new StringBuilder("&r");
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) != ' ') {
                double t = text.length() == 1 ? 0 : i / (text.length() - 1.0);
                int colour = 0;
                for (int shift = 16; shift >= 0; shift -= 8) {
                    int a = start >> shift & 255;
                    colour |= (int) Math.round(a + ((end >> shift & 255) - a) * t) << shift;
                }
                out.append(String.format("&#%06X", colour)).append(style);
            }
            out.append(text.charAt(i));
        }
        return out.toString();
    }

    private static CosmeticDefinition finisher(String id, String name, Material icon, Particle particle) {
        return effect(id, name, "kill", CosmeticType.KILL_PARTICLE, icon, particle, null, 24);
    }

    private static CosmeticDefinition death(String id, String name, Material icon, Particle particle) {
        return effect("death_" + id, name, "death", CosmeticType.DEATH_PARTICLE, icon, particle, null, 15);
    }

    private static CosmeticDefinition trail(String id, String name, Material icon, Particle particle) {
        return effect("trail_" + id, name, "trail", CosmeticType.TRAIL_PARTICLE, icon, particle, null, 3);
    }

    private static CosmeticDefinition projectile(String id, String name, Material icon, Particle particle) {
        return effect("projectile_" + id, name, "projectile", CosmeticType.PROJECTILE_TRAIL, icon, particle, null, 1);
    }

    private static CosmeticDefinition killMessage(String id, String name, String text) {
        return effect("km_" + id, name, "kill_message", CosmeticType.KILL_MESSAGE, Material.PAPER, null, text, 0);
    }

    private static CosmeticDefinition join(String id, String name, String text) {
        return effect("join_" + id, name, "join", CosmeticType.JOIN_MESSAGE, Material.OAK_SIGN, null, "&a+ " + text, 0);
    }

    private static CosmeticDefinition quit(String id, String name, String text) {
        return effect("quit_" + id, name, "quit", CosmeticType.QUIT_MESSAGE, Material.SPRUCE_SIGN, null, "&c- " + text, 0);
    }

    private static CosmeticDefinition effect(String id, String name, String category, CosmeticType type, Material icon,
                                             Particle particle, String text, int count) {
        return new CosmeticDefinition(PREFIX + id, name, category, type, icon, particle, null, null, text,
            "enthusia.cosmetics.use", count, .25, .02, 0);
    }
}
