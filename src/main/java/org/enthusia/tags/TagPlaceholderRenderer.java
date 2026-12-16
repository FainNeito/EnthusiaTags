package org.enthusia.tags;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import java.util.function.UnaryOperator;

public final class TagPlaceholderRenderer {
    private static final String TAG_TOKEN = "enthusia_selected_tag";
    private static final String PLAYER_TOKEN = "enthusia_tag_player";
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private record Format(String line, String id, String frame, String name) {}
    // Only cache the template before PlaceholderAPI sees it. Frames and config changes get distinct keys.
    private static final java.util.Map<Format, TagPlaceholderOutput> FORMATS =
        java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, 0.75f, true) {
            @Override protected boolean removeEldestEntry(java.util.Map.Entry<Format, TagPlaceholderOutput> entry) {
                return size() > 512;
            }
        });

    private TagPlaceholderRenderer() {
    }

    public static TagPlaceholderOutput render(String lineFormat,
                                              TagDefinition tag,
                                              String playerName,
                                              UnaryOperator<String> externalPlaceholders) {
        return render(lineFormat, tag, playerName, externalPlaceholders, null);
    }

    static TagPlaceholderOutput render(String lineFormat, TagDefinition tag, String playerName,
                                       UnaryOperator<String> externalPlaceholders, Long elapsedMillis) {
        if (tag == null) {
            return TagPlaceholderOutput.EMPTY;
        }
        String tagText = elapsedMillis != null && tag.animation() != null
            ? tag.animation().frame(elapsedMillis) : tag.getTagText();
        Format key = new Format(lineFormat, tag.getId(), tagText, playerName);
        TagPlaceholderOutput base = FORMATS.get(key);
        if (base == null) {
            base = format(lineFormat, tag.getId(), tagText, playerName);
            FORMATS.put(key, base);
        }
        String expanded = externalPlaceholders.apply(base.miniMessage());
        return expanded == null || expanded.equals(base.miniMessage()) ? base : output(expanded, tag.getId());
    }

    private static TagPlaceholderOutput format(String lineFormat, String id, String tagText, String playerName) {
        Component playerComponent = Component.text(playerName == null ? "" : playerName);
        Component tagComponent = deserializeTag(tagText, playerComponent, playerName);
        String template = TagTextFormat.canonicalMiniMessage(lineFormat)
            .replace("{tag}", '<' + TAG_TOKEN + '>')
            .replace("{player}", '<' + PLAYER_TOKEN + '>');

        String rendered;
        try {
            Component line = MINI_MESSAGE.deserialize(template,
                Placeholder.component(TAG_TOKEN, tagComponent),
                Placeholder.component(PLAYER_TOKEN, playerComponent));
            rendered = MINI_MESSAGE.serialize(line);
        } catch (RuntimeException ex) {
            rendered = template
                .replace('<' + TAG_TOKEN + '>', TagTextFormat.canonicalMiniMessage(tagText))
                .replace('<' + PLAYER_TOKEN + '>', TagTextFormat.safeDynamicValue(playerName));
        }

        return output(rendered, id);
    }

    private static TagPlaceholderOutput output(String rendered, String id) {
        return new TagPlaceholderOutput(
            rendered,
            TagTextFormat.plainText(rendered),
            id,
            TagTextFormat.legacyText(rendered)
        );
    }

    private static Component deserializeTag(String tagText, Component playerComponent, String playerName) {
        String template = TagTextFormat.canonicalMiniMessage(tagText)
            .replace("{player}", '<' + PLAYER_TOKEN + '>');
        try {
            return MINI_MESSAGE.deserialize(template, Placeholder.component(PLAYER_TOKEN, playerComponent));
        } catch (RuntimeException ex) {
            return Component.text((tagText == null ? "" : tagText)
                .replace("{player}", playerName == null ? "" : playerName));
        }
    }
}
