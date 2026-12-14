package org.enthusia.tags.cosmetics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.enthusia.tags.EnthusiaTagsPlugin;
import org.enthusia.tags.rewards.RewardService;

/** Optional styles, never automatic selections. A permission or a display tag alone cannot unlock them. */
final class FirstLightPresence {
    private static final String LIGHT = "first_light_2027";
    private static final String DAWN = "dawn_2027";
    private static final CosmeticDefinition JOIN = message("ny2027_daybreak", "&#FFD483Daybreak", "join",
        CosmeticType.JOIN_MESSAGE, Material.SUNFLOWER,
        "&#FFD483+ &r{prefix}{player} &#FFF3D6arrived with the first light.");
    private static final CosmeticDefinition QUIT = message("ny2027_afterglow", "&#EF7767Afterglow", "quit",
        CosmeticType.QUIT_MESSAGE, Material.FIREWORK_STAR,
        "&#E16659- &r{prefix}{player} &#FFD4B6slipped into the afterglow.");

    private FirstLightPresence() {}

    /** Reserve even malformed administrator IDs so a rejected definition cannot silently become a bonus. */
    static List<String> install(Map<String, CosmeticDefinition> choices, Set<String> categories, Set<String> configured) {
        var warnings = new ArrayList<String>();
        for (var style : List.of(JOIN, QUIT)) {
            String id = style.getId();
            if (choices.get(id) == style) continue;
            if (!categories.contains(style.getCategory())) {
                warnings.add("First Light 2027: skipping " + id + "; missing category " + style.getCategory());
            } else if (configured.stream().anyMatch(id::equalsIgnoreCase) || choices.containsKey(id)) {
                warnings.add("First Light 2027: skipping " + id + "; ID already in use");
            } else {
                choices.put(id, style);
            }
        }
        return warnings;
    }

    static List<String> bonuses(Map<String, CosmeticDefinition> choices) {
        var lines = new ArrayList<String>();
        if (choices.get(JOIN.getId()) == JOIN) lines.add("&7Daybreak join message in /cosmetics");
        if (choices.get(QUIT.getId()) == QUIT) lines.add("&7Afterglow leave message in /cosmetics");
        return lines;
    }

    static List<String> source(RewardService rewards) {
        var card = rewards != null && rewards.isAvailable() ? rewards.getRewards().get(LIGHT) : null;
        if (card == null || card.isHiddenUntilEarned()) return List.of("&7No public claim currently available.");
        String claim = "new_year_2027".equalsIgnoreCase(card.getCategory())
            ? "&7Claim: &f/rewards &7> Holidays > New Year 2027" : "&7Claim in &f/rewards";
        return List.of("&7Source: &f" + card.getName(), "&7Watch any New Year show near the stage.", claim);
    }

    static boolean matches(CosmeticDefinition effect) { return effect == JOIN || effect == QUIT; }

    static boolean owns(EnthusiaTagsPlugin plugin, UUID player) {
        var rewards = plugin.getRewardService();
        var tags = plugin.getTagService();
        return rewards != null && tags != null && rewards.isClaimed(player, LIGHT)
            && tags.canUseEarnedCosmetic(player, tags.getRegistry().get(LIGHT))
            && tags.canUseEarnedCosmetic(player, tags.getRegistry().get(DAWN));
    }

    private static CosmeticDefinition message(String id, String name, String category,
                                                CosmeticType type, Material icon, String text) {
        return new CosmeticDefinition(id, name, category, type, icon, null, null, null, text,
            "enthusia.cosmetics.use", 0, 0, 0, 0);
    }
}
