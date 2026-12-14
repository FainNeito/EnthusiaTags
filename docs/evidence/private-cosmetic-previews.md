# Private cosmetic previews

T-1159, T-1161 · REQ-1159, REQ-1162 through REQ-1165 · 14 December 2026

## What changed

- In `/cosmetics`, turn on **Preview Only** in a category and tap a card, or right-click a supported card in either mode. With the spyglass off, left-click still selects or clears an available style. Locked samples never grant access.
- `/tags` still starts in the owned collection. Its **Preview Tags** spyglass opens a separate public catalog. Tap or right-click a tagged card in that catalog for a sample in the action bar, using the normal style and animation renderer. This is not a nametag change.
- In `/rewards`, turn on **Preview Only** in the list and tap a marked card, or use right-click. With the spyglass on, claim and retry actions are inactive, including on unmarked cards. A listed tag (including a multi-tag reward), direct holiday tag or unambiguous registered cosmetic can be sampled without claiming. An exact literal grant is read as data, never executed. No inference from arbitrary commands, unrelated providers or descriptions. The external KOTH guide retains its own controls.
- Existing public command roots and permission nodes are unchanged. No new player or staff commands. No claim, equipment, entitlement, currency, active-trail, provider or database migration is required.

## Boundaries

Samples are bound to the server-side holder and slot. The listener rechecks the player, menu, permission, registered object and visibility before playback. A private reward-to-tag index protects older tag definitions that lack a direct visibility field. Unavailable reward evidence never widens the public gallery. Right-click is not routed through a claim. Moving between preview pages and closing for playback skip the normal queued-item retry for that transition only.

Effects use viewer-only particle and sound methods. A short moving path stands in for a live projectile or player trail. No projectile, dropped item, TNT entity, public death or join event is created. The explosion is visual/audio only. KOTH retains its separate cap, and a busy sample reports that it could not start. Trails have 16 frames and animated tags have 24 scheduled frames; neither becomes an ambient effect. Private timers stop on replacement, logout or disable.

The four bundled legacy totem entries use the current particle name; installed `TOTEM` entries still parse. Dragon breath now supplies its required float payload in both the private and existing gameplay particle emitters. This does not activate disabled trails. Invalid or unsupported custom particle data is not silently rendered as a different effect. Only the existing supported effect families are covered.

Original join, quit and death lines are explicitly marked vanilla examples. Native style text and the local viewer's name are shown where possible; external rank prefixes, third-party chat processing and overhead nametag output are not simulated. The menu does not represent a previewable style as proof it is currently earnable.

## T-1161 verification

The first regression pass reproduced the mixed-case collision on both upgrade paths and the invalid action hint. After correction, the isolated Java 25 build passed 422 tests with the pinned RoseChat contract, plus the shaded SQLite read-only probe. EARS validation, 12 SPEAR tests and 11 companion tooling tests passed. Tests cover claimable and unmarked taps, mode and page changes, re-bound samples, Java shortcuts, public filters, disabled or private grants, and parent summary de-duplication. These are not native Bedrock or production results.

## Earlier T-1159 verification

Fork: `FainNeito/enthusiatags` main `a78d593273c322584a4d40ce6d91f3c324c8148e`. No parent repository changes. This is a review candidate, not a release.

| Check | Result |
| --- | --- |
| Before the fix | 78 of 98 bundled rows lacked playback, after accounting for the obsolete particle enum. |
| Standalone source | Java 25.0.3, Maven 3.9.11 offline clean verify: 412 tests in 111 suites, 0 failures, errors or skips. Shaded SQLite validation passed. |
| Bundled styles | All 98 entries across all 11 effect types passed the support test. The menu retains three labeled Original samples. |
| Private visibility | Additional offline test against the built JAR with mock records: both gated styles rendered with matching evidence only. Missing, unloaded, stale, mixed or unavailable evidence denied. No actual grants, commands or world reads. |
| Optional integration | The same source-only patch also applied cleanly over the unmerged New Year work and passed 39 focused tests. That overlay is not included in the standalone JAR. |
| Java packet probe | Two ordinary protocol peers exercised the preview paths on a precursor build. For final JAR identity and independent action counts see the accompanying QA receipt. |
| Native demonstration | Loopback Java 26.4 through ViaVersion 5.13.0 to Leaf 26.3 build 39, opt-in catalog on the separate overlay. A local-only adapter calls public preview methods; it does not simulate every inventory click. |

A temporary local catalog used sanitized public definitions from the 11 December snapshot, optional KOTH styles and the separate First Light candidate. The result was 77 visual effects, 49 chat entries and 124 public tag styles. Two private styles were excluded. This is a comparison catalog, **not** a statement that these add-ons or unmerged styles are on production.

## Portability check

With each JAR, the Leaf 26.3 runtime classpath produced 364 clean action-bar components across all 124 public styles, sampling 25 frames for each of the ten animations. The same offline probe using the Maven API/test classpath instead showed literal MiniMessage gradient markup in 22 frames across four voting styles (50, 100, 500 and 1,000). Both classpaths contained the same Adventure MiniMessage 5.2.0 artifact. The observed difference is classpath-dependent; its underlying cause was not isolated. Do not infer other server platforms are supported without repeating the check.

The message sweep used a regular name and an Alex collision case to exercise the sample victim fallback: 47 chat entries on standalone plus the archived and KOTH catalog, 49 with both First Light entries. No unresolved substitutions or interactive actions appeared. Server-side readiness, representative footage and individual GUI clicks remain separate checks.

## Recheck before release

Build the reviewed fork merge from a clean checkout with the repository's required local dependencies. Recheck both the running and staged versions, active configuration, commands and permissions. Validate the native client pack and any chat/nametag integrations with their own providers and test touch input separately. No live-server operations, hosted merge or Bedrock acceptance are implied.
