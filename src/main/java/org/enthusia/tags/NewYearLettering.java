package org.enthusia.tags;

import java.util.ArrayList;
import java.util.Map;
import java.util.StringJoiner;
import net.kyori.adventure.text.format.TextColor;

/**
 * Two optional Java pack faces. The component itself is safe to publish before the pack:
 * only clients with the matching language entry expand its styled argument. Others get
 * the literal title, not a string of missing-font boxes. Plain/legacy exports use it too.
 */
final class NewYearLettering {
    private enum Motion {
        SUNRISE(80, 0xFF7960, 0xFFB844, 0xFFF7D5),
        PEARL(120, 0x68B8FF, 0xB59AFF, 0xF8F4FF);

        private final int steps;
        private final TextColor base;
        private final TextColor middle;
        private final TextColor highlight;

        Motion(int steps, int base, int middle, int highlight) {
            this.steps = steps;
            this.base = TextColor.color(base);
            this.middle = TextColor.color(middle);
            this.highlight = TextColor.color(highlight);
        }

        private String tint(double x, double time) {
            // One warm crest from left to right; two cold crests radiating from the center.
            double offset = this == SUNRISE ? 0.65 * x : 0.5 * Math.abs(2 * x - 1);
            float light = (float) Math.cos(2 * Math.PI * (offset - time));
            return (light < 0 ? TextColor.lerp(light + 1, base, middle)
                : TextColor.lerp(light, middle, highlight)).asHexString();
        }

        private EquippedTagAnimation compose(String id, String label, String font, String fallback) {
            // One stop per character (including spaces). Build once, never in the placeholder hot path.
            var frames = new ArrayList<String>(steps);
            for (int n = 0; n < steps; n++) {
                var stops = new StringJoiner(":");
                for (int i = 0; i < label.length(); i++) {
                    stops.add(tint((double) i / (label.length() - 1), (double) n / steps));
                }
                String lettering = "<gradient:" + stops + "><font:enthusia:newyear/" + font + ">"
                    + label + "</font></gradient>";
                frames.add("<!italic><!bold><" + fallback + "><lang_or:enthusia.newyear." + id
                    + ":\"" + label + "\":\"" + lettering + "\"></" + fallback + "></!bold></!italic>");
            }
            // Fixed display and chat lines sample a representative frame. Only timed surfaces move.
            return new EquippedTagAnimation(frames.get(this == SUNRISE ? 26 : 0), false, frames);
        }
    }

    private static final String FIRST = "first_light_2027";
    private static final String DAWN = "dawn_2027";
    private static final Map<String, EquippedTagAnimation> FACES = Map.of(
        FIRST, Motion.SUNRISE.compose(FIRST, "First Light 2027", "solstice", "#FFD679"),
        DAWN, Motion.PEARL.compose(DAWN, "Dawn of '27", "daybreak", "#B7CAFF")
    );

    private NewYearLettering() { }

    static TagDefinition present(TagDefinition original, boolean enabled) {
        String id = original.getId();
        EquippedTagAnimation face = FACES.get(id);
        if (face == null || !enabled || original.animation() != null) return original;
        // Do not overwrite even a one-field admin customization. Never persist presentation.
        boolean defaultTitle = HolidayTagCatalog.tags().stream().anyMatch(tag -> tag.id().equals(id)
            && tag.displayName().equals(original.getDisplayName()) && tag.displayName().equals(original.getTagText()));
        if (!defaultTitle) return original;
        String still = face.template();
        return new TagDefinition(id, still, still, original.getIcon(), original.getDescription(),
            original.getHiddenUntilReward(), face);
    }

    static EquippedTagAnimation afterEdit(TagDefinition old) {
        return old.animation() == FACES.get(old.getId()) ? null : old.animation();
    }
}
