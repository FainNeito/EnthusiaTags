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
        // Let chat and the nameplate renderer apply their normal shadows.
        String text = "<font:enthusia:koth/" + font + ">" + bundle.title() + "</font>";
        String still = tag.getTagText().replace(bundle.title(), text);
        String animated = tag.animation().template().replace(bundle.title(), text);
        return new Bundle(new TagDefinition(tag.getId(), still, still, tag.getIcon(), tag.getDescription(),
            null, EquippedTagAnimation.kothTitle(animated)), bundle.title(), bundle.effects());
    }).toList();

    /** For monthly Crown KOTH winners, earned by number of wins. KOTH issues each claim. */
    private static final List<Bundle> CROWN = List.of(
        new Bundle(crownTitle("koth_crown_of_sorrow", "<#DCD3B3>Crown of</#DCD3B3> <#C4382C>Sorrow</#C4382C>",
            "Win it once", "Title only"), "Crown of Sorrow", List.of()),
        new Bundle(crownTitle("koth_crown_still_warm", "<#DCD3B3>Still</#DCD3B3> <#C4382C>Warm</#C4382C>",
            "Win it 2 times", "Also unlocks: Still Warm (join) + Not Far (leave)"), "Still Warm", List.of(
            effect("koth_still_warm", "&#C4382CStill Warm", "join", CosmeticType.JOIN_MESSAGE,
                Material.SOUL_LANTERN, null, "&a+ &r{prefix}{player} &#DCD3B3has come back. It was still warm.", 0),
            effect("koth_not_far", "&#C4382CNot Far", "quit", CosmeticType.QUIT_MESSAGE,
                Material.SOUL_TORCH, null, "&c- &r{prefix}{player} &#DCD3B3has gone. Not far.", 0))),
        new Bundle(crownTitle("koth_crown_given", "<#DCD3B3>Given to the</#DCD3B3> <#C4382C>Crown</#C4382C>",
            "Win it 3 times", "Also unlocks: Given to the Crown (kill)"), "Given to the Crown", List.of(
            effect("koth_given_to_the_crown", "&#C4382CGiven to the Crown", "kill_message", CosmeticType.KILL_MESSAGE,
                Material.NETHERITE_HELMET, null, "&#C4382C{killer} &#DCD3B3gave &#C4382C{victim} &#DCD3B3to the Crown.", 0))));

    private static final List<Bundle> EXTRA = buildExpansion(false);
    private static final List<Bundle> EXTRA_PACK = buildExpansion(true);

    public static List<Bundle> expansion(boolean fonts) { return fonts ? EXTRA_PACK : EXTRA; }

    private static List<Bundle> buildExpansion(boolean fonts) {
        return List.of(
            milestone(fonts,"Hillbreaker","breaker",50,false,"#14d6bd:#acffff","Volcanic",
                kill("volcanic","Volcanic",Material.MAGMA_BLOCK,Particle.FLAME)),
            milestone(fonts,"Sovereign","sovereign",100,false,"#af75ff:#ffb7f8",""),
            milestone(fonts,"King of the Hill","victor",200,false,"#ffad18:#fff593","Golden Victory",
                kill("golden_victory","Golden Victory",Material.GOLD_INGOT,Particle.FIREWORK)),
            milestone(fonts,"United","united",1,true,"#32ee94:#c3ff85","Guild victory announcement"),
            milestone(fonts,"Vanguard","vanguard",5,true,"#3694ff:#89ffff","Guild join message"),
            milestone(fonts,"Warbound","warbound",25,true,"#ff4c18:#ffbc51","Crimson Slash",
                kill("crimson_slash","Crimson Slash",Material.REDSTONE,Particle.CRIT)),
            milestone(fonts,"Conqueror","conqueror",50,true,"#ffbc19:#ffffac",""),
            milestone(fonts,"Dominion","dominion",100,true,"#cd124b:#ff7890",""),
            milestone(fonts,"Dynasty","dynasty",200,true,"#a969ff:#ffc2ff","Dynasty Ascension on guild victory"));
    }

    private static CosmeticDefinition kill(String id,String title,Material icon,Particle particle) {
        return effect("koth_"+id,title,"kill",CosmeticType.KILL_PARTICLE,icon,particle,null,24);
    }

    private static Bundle milestone(boolean fonts,String name,String font,int wins,boolean guild,
                                    String gradient,String extra,CosmeticDefinition... effects) {
        String id="koth_"+name.toLowerCase(java.util.Locale.ROOT).replace(' ','_');
        String label=fonts ? name.toUpperCase(java.util.Locale.ROOT) : name;
        String text="<gradient:"+gradient+">"+label+"</gradient>";
        if (fonts) {
            if (font.equals("dominion")) text="<white></white>";
            text="<font:koth:"+font+">"+text+"</font>";
        }
        var lore=new java.util.ArrayList<String>();
        lore.add("&b"+wins+" qualifying "+(guild?"Guild":"Solo")+" KOTH "+(wins==1?"win":"wins"));
        if (!extra.isBlank()) lore.add("&7Also unlocks: &f"+extra);
        lore.add("&7Progress: &f/koth challenges");
        lore.add("&7Claim: &f/koth claims");
        return new Bundle(new TagDefinition(id,text,text,Material.NAME_TAG,lore), name,List.of(effects));
    }

    public static boolean installedTitle(TagDefinition tag) {
        return tag!=null && java.util.stream.Stream.of(EXTRA,EXTRA_PACK,CROWN).flatMap(List::stream)
            .anyMatch(b->b.effects().isEmpty() && b.tag()==tag);
    }

    private KothCollection() { }

    public record Bundle(TagDefinition tag, String title, List<CosmeticDefinition> effects) { }

    public static CosmeticDefinition previewEffect(String tagId, int index) {
        if (index < 0 || index >= 3) return null;
        return java.util.stream.Stream.of(BUNDLES, EXTRA, CROWN).flatMap(List::stream)
            .filter(bundle -> bundle.tag().getId().equals(tagId) && index < bundle.effects().size())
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

    private static TagDefinition crownTitle(String id, String words, String requirement, String unlocks) {
        // Trembles like the Crown KOTH's words instead of carrying the other titles' moving gradient.
        String text = "<shadow:#240A07FF>" + words + "</shadow>";
        List<String> lore = List.of("&7Source: &fMonthly Crown KOTH", "&b" + requirement,
            "&7Yours to keep after the Crown moves on", "&7" + unlocks, "&7Claim: &f/koth claims");
        return new TagDefinition(id, text, text, Material.NETHERITE_HELMET, lore, null);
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
        return install(registry,categories,cosmetics,requirements,packFonts,false);
    }

    public static boolean install(TagRegistry registry, Set<String> categories,
                                  Map<String,CosmeticDefinition> cosmetics, Map<String,Bundle> requirements,
                                  boolean packFonts,boolean extended) {
        List<Bundle> bundles = new java.util.ArrayList<>(packFonts ? PACK : BUNDLES);
        bundles.addAll(CROWN);
        if (extended) bundles.addAll(expansion(packFonts));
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
        for (Bundle bundle : java.util.stream.Stream.of(BUNDLES,PACK,EXTRA,EXTRA_PACK,CROWN).flatMap(List::stream).toList()) {
            String id = bundle.tag().getId();
            if (registry.get(id) == bundle.tag()) registry.unregister(id);
        }
    }
}
