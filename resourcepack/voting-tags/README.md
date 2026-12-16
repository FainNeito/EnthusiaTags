# Voting tag fonts

Merge the contents of `pack/` into the existing Java resource pack input. Ship
the per-font licenses from `licenses/` with any distributed pack. Each font
comes from its matching family in the [Google Fonts repository](https://github.com/google/fonts/tree/main/ofl).
The supplied font files are unmodified. Font keys are isolated under
`enthusia:vote/`, and none replaces Minecraft's default font.

| Votes | Title | Typeface | Equipped effect |
| --- | --- | --- | --- |
| 1 | First Spark | Pixelify Sans | One flickering gold spark; the letters stay readable |
| 25 | Copper Voice | Alegreya SC | Copper and verdigris pulse |
| 50 | Ember Herald | Rye | Hot orange and scarlet wave |
| 100 | Gilded Standard | Cinzel | Gold leaf gleam |
| 250 | Sunforged | Black Ops One | Molten orange and yellow pulse |
| 500 | Dawnkeeper | Uncial Antiqua | Violet and pale blue sunrise sweep |
| 1,000 | Eternal Beacon | Orbitron | Cyan and violet beam between two stars |

EnthusiaTags keeps `tag-text` in the default font for chat, with a distinct
palette and mark for every tier. `animation-text` contains the custom font
and motion for the equipped display. Use the animated placeholder only where
the Java pack is available and the display refreshes. Keep the static
placeholder for packless clients and Bedrock until rendering is verified.

For an existing server, merge the seven tag definitions into the live Tags
catalog, preserving unrelated settings. Existing earned IDs and thresholds
stay the same. Verify each font at chat scale, placeholder refresh, private tag
visibility, and one static fallback before using these on production. This
catalog does not define or grant the separate Sun Laurel monthly reward.
