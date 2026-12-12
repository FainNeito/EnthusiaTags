package org.enthusia.tags;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.enthusia.tags.cosmetics.CosmeticDefinition;
import org.enthusia.tags.cosmetics.CosmeticType;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Optional catalog only. KOTH, not Tags, adjudicates wins and issues the one durable tag claim. */
public final class KothCollection {
    // No dependency on a new client font or unknown glyph. The animated gradient is a pack-safe fallback.
    private static final List<Bundle> BUNDLES = List.of(
        new Bundle(title("koth_first_ascent", "First Ascent", Material.BLUE_ICE,
            "#94d5eb:#ecfdff:#b7eff5:#94d5eb", "1 win | 1 rival side", "1 UTC day | 2m scoring",
            "Rimefall + Summit Call", "Leave message: Frostline Farewell"),
            "First Ascent", List.of(
            effect("koth_rimefall", "&bRimefall", "kill", CosmeticType.KILL_PARTICLE,
                Material.SNOWBALL, Particle.SNOWFLAKE, null, 24),
            effect("koth_summit_call", "&bSummit Call", "join", CosmeticType.JOIN_MESSAGE,
                Material.GOAT_HORN, null, "&#8BC6B7+ &r{prefix}{player} &#B9DCE8has returned from the summit.", 0),
            effect("koth_frostline_farewell", "&#DDB0A0Frostline Farewell", "quit", CosmeticType.QUIT_MESSAGE,
                Material.PACKED_ICE, null, "&#D98F8C- &r{prefix}{player} &#DCC0D2has departed beyond the frostline.", 0))),
        new Bundle(title("koth_contender", "Contender", Material.ORANGE_BANNER,
            "#f39b5e:#ffc681:#ffebbb:#ffc681:#f39b5e", "5 wins | 3 rival sides", "3 UTC days | 30m scoring",
            "Ember Sigil + Emberwake", "Kill message: Standard Breaker"),
            "Contender", List.of(
            effect("koth_ember_sigil", "&6Ember Sigil", "kill", CosmeticType.KILL_PARTICLE,
                Material.FIRE_CHARGE, Particle.FLAME, null, 24),
            effect("koth_emberwake", "&6Emberwake", "death", CosmeticType.DEATH_PARTICLE,
                Material.CAMPFIRE, Particle.SMALL_FLAME, null, 14),
            effect("koth_standard_breaker", "&6Standard Breaker", "kill_message", CosmeticType.KILL_MESSAGE,
                Material.ORANGE_BANNER, null, "&6{killer} &7broke &6{victim}&7's standard.", 0))),
        new Bundle(title("koth_veteran", "Warzone Veteran", Material.BLACK_BANNER,
            "#e68a98:#f1ab99:#ffdf9e:#f1ab99:#e68a98", "25 wins | 10 rival sides", "14 UTC days | 3h scoring",
            "Black Banner + Last Light", "Kill message: Beneath the Ice"),
            "Warzone Veteran", List.of(
            effect("koth_black_banner", "&5Black Banner", "kill", CosmeticType.KILL_PARTICLE,
                Material.BLACK_BANNER, Particle.SQUID_INK, null, 20),
            effect("koth_last_light", "&eLast Light", "death", CosmeticType.DEATH_PARTICLE,
                Material.GLOW_BERRIES, Particle.WAX_ON, null, 15),
            effect("koth_beneath_the_ice", "&bBeneath the Ice", "kill_message", CosmeticType.KILL_MESSAGE,
                Material.PACKED_ICE, null, "&b{killer} &7sent &b{victim} &7beneath the ice.", 0)))
    );

    private static final List<Bundle> PACK = BUNDLES.stream().map(bundle -> {
        TagDefinition tag = bundle.tag();
        String font = switch (tag.getId()) {
            case "koth_first_ascent" -> "germaniaone";
            case "koth_contender" -> "medievalsharp";
            case "koth_veteran" -> "unifrakturcook";
            default -> throw new IllegalStateException("Unmapped KOTH typeface");
        };
        // Avoid a second, offset stippled contour on translucent nameplates.
        String text = "<shadow:#00000000><font:enthusia:koth/" + font + ">" + bundle.title() + "</font></shadow>";
        String still = tag.getTagText().replace(bundle.title(), text);
        String animated = tag.animation().template().replace(bundle.title(), text);
        return new Bundle(new TagDefinition(tag.getId(), still, still, tag.getIcon(), tag.getDescription(),
            null, EquippedTagAnimation.kothTitle(animated)), bundle.title(), bundle.effects());
    }).toList();

    private KothCollection() { }

    public record Bundle(TagDefinition tag, String title, List<CosmeticDefinition> effects) { }

    public static CosmeticDefinition previewEffect(String tagId, int index) {
        if (index < 0 || index >= 3) return null;
        return BUNDLES.stream().filter(bundle -> bundle.tag().getId().equals(tagId))
            .findFirst().map(bundle -> bundle.effects().get(index)).orElse(null);
    }

    private static TagDefinition title(String id, String name, Material icon, String gradient, String requirement,
                                       String time, String pair, String... extras) {
        String animated = "<gradient:" + gradient + ":{phase}>" + name + "</gradient>";
        // The NotBounties mark is U+2620 in the default client font. Keep the flanks
        // outside both the moving gradient and the optional Gothic title font.
        String flank = switch (id) {
            case "koth_contender" -> "<font:minecraft:default><#ffc681>\u2620</#ffc681></font>";
            case "koth_veteran" -> "<font:minecraft:default><#f1ab99>\u2620\u2620</#f1ab99></font>";
            default -> "";
        };
        if (!flank.isEmpty()) animated = flank + " " + animated + " " + flank;
        String still = animated.replace(":{phase}", "");
        List<String> lore = new java.util.ArrayList<>();
        lore.add("&7Source: &fPublic KOTH");
        lore.add("&b" + requirement);
        lore.add("&b" + time);
        // Arena scope and scoring eligibility belong to the active KOTH policy.
        lore.add("&7Full rules: &f/koth challenges");
        lore.add("&7Also unlocks: &f" + pair);
        for (String extra : extras) lore.add("&b" + extra);
        lore.add("&7Claim this set: &f/koth claims");
        return new TagDefinition(id, still, still, icon, lore, null, EquippedTagAnimation.kothTitle(animated));
    }

    private static CosmeticDefinition effect(String id, String name, String category, CosmeticType type,
                                              Material icon, Particle particle, String text, int count) {
        return new CosmeticDefinition(id, name, category, type, icon, particle, null, null, text,
            "enthusia.cosmetics.use", count, 0.32, 0.035, 0.0);
    }

    /** Never replace existing custom IDs, even partially. Owners keep their existing selections. */
    public static boolean install(TagRegistry registry, Set<String> categories,
                                  Map<String, CosmeticDefinition> cosmetics, Map<String, Bundle> requirements,
                                  boolean packFonts) {
        List<Bundle> bundles = packFonts ? PACK : BUNDLES;
        for (Bundle bundle : bundles) {
            if (!canInstall(bundle, registry, categories, cosmetics)) return false;
        }
        for (Bundle bundle : bundles) {
            registry.register(bundle.tag());
            for (CosmeticDefinition effect : bundle.effects()) {
                cosmetics.put(effect.getId(), effect);
                requirements.put(effect.getId(), bundle);
            }
        }
        return true;
    }

    private static boolean canInstall(Bundle bundle, TagRegistry registry, Set<String> categories,
                                      Map<String, CosmeticDefinition> cosmetics) {
        TagDefinition existing = registry.get(bundle.tag().getId());
        if (existing != null && existing != bundle.tag()) return false;
        for (CosmeticDefinition effect : bundle.effects()) {
            if (!categories.contains(effect.getCategory()) || cosmetics.containsKey(effect.getId())) return false;
        }
        return true;
    }

    public static void unregister(TagRegistry registry) {
        for (Bundle bundle : java.util.stream.Stream.concat(BUNDLES.stream(), PACK.stream()).toList()) {
            String id = bundle.tag().getId();
            if (registry.get(id) == bundle.tag()) registry.unregister(id);
        }
    }
}
