package org.enthusia.tags;

import java.util.List;
import java.util.Locale;

/** Bounded, clock-driven color only. No per-player timer, state, font changes or glyph substitution. */
record EquippedTagAnimation(String template, boolean koth, List<String> frames) {
    private static final String PHASE_TOKEN = "{phase}";
    private static final int FRAMES = 16;
    private static final long FRAME_MILLIS = 250;
    private static final long SMOOTH_FRAME_MILLIS = 100;
    static final long NEW_YEAR_FRAME_MILLIS = 50;
    private static final String[] KOTH_PHASES = kothPhases();

    EquippedTagAnimation {
        frames = List.copyOf(frames);
    }

    EquippedTagAnimation(String template, boolean koth) {
        this(template, koth, List.of());
    }

    EquippedTagAnimation(String template) {
        this(template, false);
    }

    static EquippedTagAnimation from(String template) {
        return template == null || !template.contains(PHASE_TOKEN) ? null : new EquippedTagAnimation(template);
    }

    static EquippedTagAnimation kothTitle(String template) {
        if (!template.contains(PHASE_TOKEN)) throw new IllegalArgumentException("KOTH gradient requires a phase");
        return new EquippedTagAnimation(template, true);
    }

    private static String[] kothPhases() {
        // A single slow glint moves only 12% of the gradient. The loop closes without a flash or hard turn.
        String[] phases = new String[120];
        for (int i = 0; i < phases.length; i++) {
            double phase = 0.06 * (1 + Math.sin(2 * Math.PI * i / phases.length));
            phases[i] = String.format(Locale.ROOT, "%.5f", phase);
        }
        return phases;
    }

    String frame(long elapsedMillis) {
        if (!frames.isEmpty()) {
            return frames.get(Math.floorMod(Math.floorDiv(elapsedMillis, NEW_YEAR_FRAME_MILLIS), frames.size()));
        }
        if (koth) {
            int index = Math.floorMod(Math.floorDiv(elapsedMillis, SMOOTH_FRAME_MILLIS), KOTH_PHASES.length);
            return template.replace(PHASE_TOKEN, KOTH_PHASES[index]);
        }
        long index = Math.floorMod(Math.floorDiv(elapsedMillis, FRAME_MILLIS), FRAMES);
        double phase = -1.0 + (2.0 * index / FRAMES);
        return template.replace(PHASE_TOKEN, String.format(Locale.ROOT, "%.3f", phase));
    }
}
