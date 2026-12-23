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
        new Entry("last_standing", "Last Standing", "Win a team duel alone against two or more", Material.WHITE_BANNER, "#ff8f82:#ffe1dc:#c0261d",
            List.of(finisher("last_banner", "&#CF4135Last Banner", Material.RED_BANNER, Particle.CRIT),
                killMessage("last_standing", "&#FF8F82Against the Odds", "&#FF8F82{killer} &7stood their ground and dropped &#FF8F82{victim}"))),
        new Entry("nobody_left", "Apex", "Defeat 50 different opponents", Material.WITHER_SKELETON_SKULL, "#c79bff:#f3e6ff:#7a3fd1",
            List.of(join("apex", "&#B57BFFThe Pit Goes Quiet", "&#B57BFF☠ " + NAME + "&#B57BFF is here. " + fade("#B57BFF", "#9A5CF0", "The pit goes quiet.")),
                quit("apex", "&#B57BFFSafe for Now", "&#B57BFF☠ " + NAME + "&#B57BFF slips into the dark. " + fade("#B57BFF", "#9A5CF0", "Safe... for now.")),
                death("apex", "&#C79BFFRoyal Smoke", Material.DRAGON_BREATH, Particle.WITCH))),
        new Entry("unbroken", "Unbroken", "Reach a win streak of 20", Material.NETHER_STAR, "#9fe8ff:#ffffff:#4b8dff",
            List.of(finisher("shatterpoint", "&#9FE8FFShatterpoint", Material.AMETHYST_SHARD, Particle.END_ROD),
                killMessage("unbroken", "&#9FE8FFStill Unbroken", "&#9FE8FF{killer} &7stayed unbroken against &#9FE8FF{victim}"))),
        new Entry("pit_champion", "Pit Champion", "Win 150 duels", Material.GOLDEN_HELMET, "#ffcf1f:#fff6e0:#ff9d00",
            List.of(finisher("champions_crown", "&#FFCF1FChampion's Crown", Material.GOLDEN_HELMET, Particle.FIREWORK))),
        new Entry("eternal_champion", "Eternal Champion", "Win 300 duels", Material.BEACON, "#ffcf1f:#ff8f82:#c79bff:#6fc3ff:#ffcf1f",
            List.of(finisher("ascension", "&#FFF6E0Ascension", Material.BEACON, Particle.FIREWORK),
                killMessage("eternal", "&#FFCF1FWritten in Stone", "&#FFCF1F{killer} &7added a new name to the stone: &#FFCF1F{victim}"),
                join("eternal", "&#DDE84AThe Legend Returns", "&#DDE84A♛ " + NAME + "&#DDE84A has returned. " + fade("#DDE84A", "#C6D62E", "All rise!")),
                quit("eternal", "&#DDE84AThe Legend Rests", "&#DDE84A♛ " + NAME + "&#DDE84A leaves the throne. " + fade("#DDE84A", "#C6D62E", "The record stands.")))));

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

    /** A gentle shift between two close shades. One colour code per letter, which every chat path here understands. */
    private static String fade(String from, String to, String text) {
        int start = Integer.parseInt(from.substring(1), 16);
        int end = Integer.parseInt(to.substring(1), 16);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) != ' ') {
                double t = text.length() == 1 ? 0 : i / (text.length() - 1.0);
                int colour = 0;
                for (int shift = 16; shift >= 0; shift -= 8) {
                    int a = start >> shift & 255;
                    colour |= (int) Math.round(a + ((end >> shift & 255) - a) * t) << shift;
                }
                out.append(String.format("&#%06X", colour));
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
