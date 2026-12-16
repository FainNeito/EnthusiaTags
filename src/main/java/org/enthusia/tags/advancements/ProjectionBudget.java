package org.enthusia.tags.advancements;

final class ProjectionBudget {
    private ProjectionBudget() {}

    // Spread the old once-per-second batch over 20 ticks, starting on the first tick.
    static int at(int players, int tick) {
        return ((tick + 1) * players + 19) / 20 - (tick * players + 19) / 20;
    }
}
