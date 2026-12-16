package org.enthusia.tags.advancements;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProjectionBudgetTest {
    @Test void spreadsWorkWithoutChangingThroughput() {
        for (int players = 1; players <= 100; players++) {
            int total = 0;
            for (int tick = 0; tick < 20; tick++) {
                int batch = ProjectionBudget.at(players, tick);
                assertTrue(batch >= 0 && batch <= (players + 19) / 20);
                if (tick == 0) assertTrue(batch > 0);
                total += batch;
            }
            assertEquals(players, total);
        }
    }
}
