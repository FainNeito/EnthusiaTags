package org.enthusia.tags.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class RewardUnlockTextTest {
    private static final String TEMPLATE = "&6First Light &f2027\n&eReward ready: &f{rewards}";

    private static String plain(Component value) { return PlainTextComponentSerializer.plainText().serialize(value); }
    private static String json(Component value) { return GsonComponentSerializer.gson().serialize(value); }

    @Test void miniMessageTagNamesNeverShowTheirMarkup() {
        Component body = RewardUnlockText.body(TEMPLATE, List.of(
            "<gradient:#FF0000:#00FF00>Peppermint Royalty</gradient>",
            "<#FFD679><lang_or:enthusia.newyear.first_light_2027:\"First Light 2027\":\"<font:enthusia:newyear/solstice>First Light 2027</font>\"></#FFD679>"));
        assertTrue(plain(body).contains("Reward ready: Peppermint Royalty, "), plain(body));
        for (String markup : List.of("<gradient", "<lang_or", "<font", "{rewards}")) assertFalse(json(body).contains(markup), markup);
        assertTrue(json(body).contains("enthusia.newyear.first_light_2027"));
        assertTrue(json(body).contains("\"fallback\":\"First Light 2027\""));
    }

    @Test void legacyAndPlainNamesStillWork() {
        Component body = RewardUnlockText.body(TEMPLATE, List.of("&cRed Tag", "250.0"));
        assertEquals("First Light 2027\nReward ready: Red Tag, 250.0", plain(body));
        assertFalse(json(body).contains("&c"));
        assertTrue(plain(RewardUnlockText.body(TEMPLATE, List.of())).endsWith("Reward"));
    }
}
