package org.enthusia.tags;

import java.util.Locale;

/** Selects a bounded gradient frame without creating tasks or storing player state. */
record EquippedTagAnimation(String template) {
    private static final int FRAMES = 16;
    private static final long FRAME_MILLIS = 250;

    static EquippedTagAnimation from(String template) {
        return template == null || !template.contains("{phase}") ? null : new EquippedTagAnimation(template);
    }

    String frame(long elapsedMillis) {
        long index = Math.floorMod(Math.floorDiv(elapsedMillis, FRAME_MILLIS), FRAMES);
        double phase = -1.0 + (2.0 * index / FRAMES);
        return template.replace("{phase}", String.format(Locale.ROOT, "%.3f", phase));
    }
}
