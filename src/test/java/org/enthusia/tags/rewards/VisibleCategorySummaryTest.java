package org.enthusia.tags.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class VisibleCategorySummaryTest {
    @Test void holidayCardsUseTheVisibleSnapshotWithoutChangingClaimLists() {
        var categories = List.of(child("christmas", "holidays"), child("new_year", "holidays"),
            child("halloween", "holidays"), child("last_watch", "halloween"));
        var snow = row("silent_snow_disc", "christmas", RewardStatus.CLAIMED);
        var light = row("first_light", "new_year", RewardStatus.UNLOCKED);
        var other = row("other", "misc", RewardStatus.UNLOCKED);
        var visible = List.of(snow, light, other);
        assertEquals(new RewardMenuModel.Summary(2, 1, 1, 0, 0),
            RewardMenuModel.categorySummary(visible, categories, "holidays"));
        assertEquals(2, RewardMenuModel.categorySummary(visible, categories, null).ready());
        assertEquals(0, RewardMenuModel.categorySummary(visible, categories, "halloween").total());
        assertTrue(RewardMenuModel.select(visible, RewardMenuState.category("holidays")).isEmpty());
        assertFalse(AdvancementCategories.matches(snow.reward(), "holidays"));
        var remembered = row("remembered", "last_watch", RewardStatus.LOCKED);
        assertEquals(new RewardMenuModel.Summary(3, 1, 1, 0, 0),
            RewardMenuModel.categorySummary(List.of(snow, light, other, remembered), categories, "holidays"));
    }

    @Test void cyclesAndVirtualAdvancementPathsDoNotInflateTotals() {
        var goal = row("goal", "advancements", RewardStatus.UNLOCKED);
        var categories = List.of(child("advancements/other", "advancements"), child("advancements", "advancements/other"));
        assertEquals(1, RewardMenuModel.categorySummary(List.of(goal, goal), categories, "advancements").total());
        assertEquals(1, RewardMenuModel.categorySummary(List.of(goal), AdvancementCategories.CHILDREN, "advancements/other").ready());
        assertEquals(0, RewardMenuModel.categorySummary(List.of(goal), AdvancementCategories.CHILDREN, "advancements/express").ready());
    }

    private static RewardCategory child(String id, String parent) {
        return new RewardCategory(id, id, Material.PAPER, parent, List.of());
    }

    private static RewardMenuModel.Entry row(String id, String category, RewardStatus status) {
        var criterion = new RewardCriterion(RewardCriterionType.CUSTOM_COUNTER, 1, null, id, 0, "Goal");
        var reward = new RewardDefinition(id, id, List.of(), null, List.of(criterion), List.of(), category);
        var evaluation = new RewardEvaluation(status, Map.of(), false, status == RewardStatus.UNLOCKED, "");
        return new RewardMenuModel.Entry(reward, evaluation,
            List.of(new RewardMenuModel.Reading(criterion, OptionalLong.of(0))), 0, 0);
    }
}
