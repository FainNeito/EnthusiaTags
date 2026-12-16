# KOTH collection expansion

## Scope and plan

REQ-938 through REQ-940 cover the Tags half of the Solo and Guild milestones. Keep the original collection available on its own. Register the additional catalog only on opt-in, validate ownership for titles without kill effects and supply plain text alongside the Java bitmap fonts.

## Implementation and verification

KothCollection supplies the titles, CosmeticsService checks registration and KothKillAnimations renders Volcanic, Golden Victory and Crimson Slash. SummitCatalogTest initially failed on the missing expansion API. It now verifies both font modes, 12 registered titles, 12 effect registrations, preview lookup and removal.

After rebasing on 64d50a9 the offline Maven clean verify run passed all 459 tests using Java 25 and the RoseChat presence contract from cafa4c9. The SPEAR tooling suite passed all 12 tests. The nine Java font definitions and textures passed local glyph and bitmap checks.

## Rollout

Set both `koth-collection.enabled` and `koth-collection.split-vanilla-rewards` to true alongside the companion KOTH release. Keep `koth-collection.pack-fonts` off until the original three fonts and resource-pack/assets/koth have been integrated and client rendering verified. Test chat, tab, nametags and cosmetic previews. Bedrock rendering and live claim delivery remain unverified. Keep the collection available for pending claims. No production activation is included.
