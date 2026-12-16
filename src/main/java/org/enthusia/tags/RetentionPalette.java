package org.enthusia.tags;

import net.kyori.adventure.text.format.TextColor;

/** Shared by daily rewards and the opt-in guide only; configured reward styling stays authoritative. */
public final class RetentionPalette {
    public static final TextColor CREAM = TextColor.color(0xFFF6E0);
    public static final TextColor GOLD = TextColor.color(0xFFCF1F);
    public static final TextColor PALE_GOLD = TextColor.color(0xF2D887);
    public static final TextColor AMBER = TextColor.color(0xEDC330);
    public static final TextColor COPPER = TextColor.color(0xAD914B);
    public static final TextColor WARNING = TextColor.color(0xFFD0C6);
    public static final TextColor CRIMSON = TextColor.color(0xC0261D);
    /** Readable on the native light-gray inventory canvas, not for dark chat or item lore. */
    public static final TextColor INVENTORY_TITLE = TextColor.color(0x962019);

    private RetentionPalette() { }
}
