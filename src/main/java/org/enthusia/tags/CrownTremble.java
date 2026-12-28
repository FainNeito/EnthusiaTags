package org.enthusia.tags;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * The colours of the Crown KOTH's trembling words (EnthusiaKOTH WatcherWords). A resource pack with the Watcher's text
 * shader moves letters of exactly these colours; to everyone else they are ordinary coloured text.
 */
public final class CrownTremble {
    private static final TextColor SHIVER = TextColor.color(0xDCD3B3);
    private static final TextColor WOUND = TextColor.color(0xC4382C);
    private static final ShadowColor SHADOW = ShadowColor.shadowColor(0xFF240A07);

    private CrownTremble() {
    }

    /** Gives the trembling colours their dark shadow, which the shader moves along with the letters. */
    public static Component shadowed(Component component) {
        TextColor color = component.color();
        Component result = SHIVER.equals(color) || WOUND.equals(color) ? component.shadowColor(SHADOW) : component;
        return result.children(result.children().stream().map(CrownTremble::shadowed).toList());
    }
}
