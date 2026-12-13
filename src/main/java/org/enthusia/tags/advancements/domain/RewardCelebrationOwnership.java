package org.enthusia.tags.advancements.domain;

/** Stable reward IDs, not display titles, identify provider-owned celebrations. */
public final class RewardCelebrationOwnership {
    private RewardCelebrationOwnership() {}

    public static boolean tagsProjects(String rewardId, boolean holidaysEnabled) {
        // Holidays owns the goal beneath Mint Condition. Tags still supplies the /rewards claim.
        return !holidaysEnabled || !"silent_snow_disc".equals(rewardId);
    }

    public static boolean tagsCelebrates(String rewardId, boolean holidaysEnabled) {
        // Holidays celebrates holidays/forgotten_melody when it increments the
        // disc counter. Tags still projects and claims this reward normally.
        return tagsProjects(rewardId, holidaysEnabled) && (!holidaysEnabled || !"watcher_melody".equals(rewardId));
    }
}
