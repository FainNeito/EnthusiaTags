package org.enthusia.tags;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Seasonal event and staff-recognition tags granted with {@code tag give <player> <id>} (REQ-910).
 * Repeatable event ids are year-agnostic; commemorative editions are explicitly dated. Missing values are installed
 * without overwriting administrator edits, like {@link FrontierPortableTagCatalog}.
 */
final class HolidayTagCatalog {
    private static final Set<String> NEW_YEAR = Set.of("first_light_2027", "dawn_2027");
    private static final List<HolidayTag> DEFINITIONS = List.of(
        // Unlike repeatable holiday hunts, these two looks commemorate one specific turn of the year.
        tag("first_light_2027", "<bold><gradient:#EA504D:#FFCF59:#FFF2D7>First Light</gradient></bold> <#FFE7A5>2027", "FIREWORK_ROCKET",
            "&7Attend any New Year 2027 show near the stage. Claim in /rewards."),
        tag("dawn_2027", "<gradient:#FFF1DF:#FFC45D:#EF6752>Dawn of '27</gradient>", "SUNFLOWER",
            "&7Attend any New Year 2027 show near the stage. Claim in /rewards."),
        tag("pumpkin_patcher", "\uA0A1<bold><gradient:#82c6a2:#eee7c8>Pumpkin Patcher</gradient></bold>\uA0A1", "NAME_TAG",
            "&7Staff recognition for placing all 31 pumpkins around spawn"),
        tag("pumpkin_hunter", "<bold><gradient:#ff7b00:#ffb347>Pumpkin Hunter</gradient></bold>", "PUMPKIN",
            "&7Found 15 pumpkins in a Halloween hunt"),
        tag("no_pumpkin_left_behind", "<bold><gradient:#ff7b00:#8a2be2>No Pumpkin Left Behind</gradient>",
            "CARVED_PUMPKIN", "&7Found every pumpkin in a Halloween hunt"),
        // Ids stay on their tiers so tags earned in earlier years keep their meaning: present_seeker is 12 finds,
        // home_for_the_holidays is every find. The 2026 names swapped (owner, 2026-11-18): the full clear is Mint
        // Condition, shown with no glyphs and the default paper icon.
        tag("present_seeker", "<gradient:#c0392b:#27ae60>Home for the Holidays</gradient>", "CAMPFIRE",
            "&7Found 12 peppermints in a Christmas hunt"),
        tag("home_for_the_holidays", "<bold><gradient:#c0392b:#27ae60>Mint Condition</gradient></bold>",
            "PAPER", "&7Found every peppermint in a Christmas hunt"),
        tag("advent_keeper", "<#f4d03f>Advent Keeper", "CLOCK",
            "&7Opened the last door of the Advent calendar"),
        tag("secret_santa", "<#e74c3c>Secret <#27ae60>Santa", "CHEST",
            "&7Sent a Secret Santa gift"),
        tag("seen_the_watcher", "<#9aa0a6>Seen the <#f5f5f5>Watcher", "ENDER_EYE",
            "&7Caught a glimpse of the Watcher in the dark"),
        tag("remembered", "<#a7adb4>Remembered", "NAME_TAG",
            "&7The Last Watch"),
        // \uA0A0 is the pumpkin_king_icon glyph (resourcepack/holiday-tags), outside <bold> so it isn't drawn twice.
        tag("pumpkin_king", "\uA0A0<bold><gradient:#FF3A00:#FF5A00>Pumpkin King</gradient></bold>\uA0A0", "JACK_O_LANTERN",
            "&7The first to find every pumpkin in a Halloween hunt"),
        // \uA0A2 is the peppermint glyph and SUGAR the icon, both as Mint Condition had them; the Christmas hunt's first finishers.
        tag("peppermint_royalty", "\uA0A2<b><gradient:#FF0000:#FF4343><shadow:#FFFFFF:1>P</shadow><shadow:#FBFBFB:1>e</shadow><shadow:#F7F7F7:1>p</shadow><shadow:#F3F3F3:1>p</shadow><shadow:#EFEFEF:1>e</shadow><shadow:#EBEBEB:1>r</shadow><shadow:#E7E7E7:1>m</shadow><shadow:#E3E3E3:1>i</shadow><shadow:#DFDFDF:1>n</shadow><shadow:#DBDBDB:1>t</shadow></gradient></b> <b><gradient:#FFFFFF:#E9E9E9><shadow:#FF0000:1>R</shadow><shadow:#FF0C0C:1>o</shadow><shadow:#FF1717:1>y</shadow><shadow:#FF2222:1>a</shadow><shadow:#FF2E2E:1>l</shadow><shadow:#FF3A3A:1>t</shadow><shadow:#FF4545:1>y</shadow></gradient></b>\uA0A2", "SUGAR",
            "&7The first to find every peppermint in a Christmas hunt")
    );

    /**
     * Earlier built-in values, by config path (oldest first). A value still equal to one of these was never edited,
     * so it is upgraded to the current default; anything an administrator changed is left alone.
     */
    private static final Map<String, List<Object>> RETIRED_DEFAULTS = Map.of(
        "tags.present_seeker.display-name", List.of("<gradient:#c0392b:#27ae60>Present Seeker</gradient>",
            "<gradient:#c0392b:#27ae60>Mint Condition</gradient>"),
        "tags.present_seeker.tag-text", List.of("<gradient:#c0392b:#27ae60>Present Seeker</gradient>",
            "<gradient:#c0392b:#27ae60>Mint Condition</gradient>"),
        "tags.present_seeker.description", List.of(List.of("&7Found 12 presents in a Christmas hunt")),
        "tags.present_seeker.icon", List.of("CHEST_MINECART"),
        "tags.home_for_the_holidays.display-name", List.of("<bold><gradient:#c0392b:#27ae60>Home for the Holidays</gradient>"),
        "tags.home_for_the_holidays.tag-text", List.of("<bold><gradient:#c0392b:#27ae60>Home for the Holidays</gradient>"),
        "tags.home_for_the_holidays.description", List.of(List.of("&7Found every present in a Christmas hunt")),
        "tags.home_for_the_holidays.icon", List.of("CAMPFIRE")
    );

    private HolidayTagCatalog() {
    }

    static boolean ensureInstalled(EnthusiaTagsPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        boolean changed = false;
        for (HolidayTag tag : DEFINITIONS) {
            String root = "tags." + configuredId(config, tag.id());
            changed |= install(config, root + ".display-name", tag.displayName());
            changed |= install(config, root + ".tag-text", tag.displayName());
            changed |= install(config, root + ".icon", tag.icon());
            changed |= install(config, root + ".description", List.of(tag.description()));
        }
        if (changed) {
            plugin.saveConfig();
            plugin.getLogger().info("Installed missing holiday reward tag definitions.");
        }
        return changed;
    }

    /** The claim ledger stores lowercase IDs. YAML edits must still use the original spelling. */
    static String registryId(String configured) {
        String canonical = configured.toLowerCase(Locale.ROOT);
        return NEW_YEAR.contains(canonical) ? canonical : configured;
    }

    static String configuredId(FileConfiguration config, String canonical) {
        if (!NEW_YEAR.contains(canonical)) return canonical;
        var tags = config.getConfigurationSection("tags");
        if (tags == null || tags.contains(canonical)) return canonical;
        return tags.getKeys(false).stream().filter(canonical::equalsIgnoreCase).findFirst().orElse(canonical);
    }

    static List<HolidayTag> tags() {
        return DEFINITIONS;
    }

    private static boolean install(FileConfiguration config, String path, Object value) {
        if (config.contains(path) && !isRetiredDefault(config, path)) {
            return false;
        }
        config.set(path, value);
        return true;
    }

    /** True when the value is still one of this path's earlier built-in defaults (a description is a list). */
    private static boolean isRetiredDefault(FileConfiguration config, String path) {
        for (Object retired : RETIRED_DEFAULTS.getOrDefault(path, List.of())) {
            Object current = retired instanceof List<?> ? config.getStringList(path) : config.getString(path);
            if (retired.equals(current)) {
                return true;
            }
        }
        return false;
    }

    private static HolidayTag tag(String id, String displayName, String icon, String description) {
        return new HolidayTag(id, displayName, icon, description);
    }

    record HolidayTag(String id, String displayName, String icon, String description) {
    }
}
