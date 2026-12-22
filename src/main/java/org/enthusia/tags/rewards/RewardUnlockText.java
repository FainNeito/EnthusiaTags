package org.enthusia.tags.rewards;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.enthusia.tags.TagTextFormat;

/** The unlock template uses & codes, but tag names may be MiniMessage. Each is parsed in its own format. */
final class RewardUnlockText {
    private static final String REWARDS = "{rewards}";

    private RewardUnlockText() {}

    static Component body(String template, List<String> labels) {
        Component names = labels.isEmpty() ? Component.text("Reward")
            : Component.join(JoinConfiguration.separator(Component.text(", ")),
                labels.stream().map(TagTextFormat::deserializeCompat).toList());
        // Inserting components after parsing keeps the color the template gives plain names.
        return LegacyComponentSerializer.legacyAmpersand().deserialize(template)
            .replaceText(edit -> edit.matchLiteral(REWARDS).replacement(names));
    }
}
