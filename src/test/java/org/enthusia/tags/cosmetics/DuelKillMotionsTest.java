package org.enthusia.tags.cosmetics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class DuelKillMotionsTest {
    @ParameterizedTest
    @ValueSource(strings = {"duels_thunderclap", "duels_claw_marks", "duels_shatterpoint", "duels_champions_crown",
        "duels_ascension", "duels_last_banner"})
    void everyAnimationIsShortSmallAndStaysAroundTheFallenPlayer(String id) {
        var frames = DuelKillMotions.frames(id);
        var look = DuelKillMotions.look(id);
        assertTrue(frames.size() >= 10 && frames.size() <= 40, "ends within two seconds");
        assertTrue(look.accentFrame() >= 0 && look.accentFrame() < frames.size(), "accent burst must play");
        for (var frame : frames) {
            assertTrue(!frame.isEmpty() && frame.size() <= 12, "particle budget");
            for (var p : frame) {
                assertTrue(Math.hypot(p.x(), p.z()) <= 2.2, "stays close: " + p);
                assertTrue(p.y() >= 0 && p.y() <= 3.6, "stays at player height: " + p);
            }
        }
    }

    @Test void unknownEffectsHaveNoAnimation() {
        assertTrue(DuelKillMotions.frames("koth_unknown").isEmpty());
        assertNull(DuelKillMotions.look("koth_unknown"));
    }
}
