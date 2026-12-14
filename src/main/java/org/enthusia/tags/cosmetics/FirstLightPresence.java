package org.enthusia.tags.cosmetics;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.enthusia.tags.EnthusiaTagsPlugin;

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

    static void install(Map<String, CosmeticDefinition> choices, Set<String> categories) {
        if (!categories.containsAll(Set.of("join", "quit"))
            || choices.containsKey(JOIN.getId()) || choices.containsKey(QUIT.getId())) return;
        choices.put(JOIN.getId(), JOIN);
        choices.put(QUIT.getId(), QUIT);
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
