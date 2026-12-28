# KOTH collection (off by default)

The collection is an optional companion to the KOTH tag-only track. It does not judge matches, scan historical wins, grant permissions, give combat stats, or select anything for the player. The plugin only makes matching effects available after the existing Tags store confirms ownership of the tag for that UUID. Equipping a different title does not revoke the effects. A broad cosmetic permission is not an earned tag.

| Durable tag | Optional effects in the existing Cosmetics menu |
| --- | --- |
| koth_first_ascent | Rimefall (snowflake kill animation), Summit Call (arrival message), Frostline Farewell (leave message) |
| koth_contender | Ember Sigil (flame kill animation), Emberwake (small flames on death), Standard Breaker (kill message) |
| koth_veteran | Black Banner (ink kill animation), Last Light (gold flecks on death), Beneath the Ice (kill message) |

## Crown of Sorrow

Verified monthly Crown KOTH wins queue claims in EnthusiaKOTH, redeemed with
`/koth claims`. Winners keep them after the Crown moves on.

| Crown wins | Title | Also unlocks |
| ---: | --- | --- |
| 1 | Crown of Sorrow | nothing else |
| 2 | Still Warm | Join: {player} has come back. It was still warm.<br>Leave: {player} has gone. Not far. |
| 3 | Given to the Crown | Kill: {killer} gave {victim} to the Crown. |

The titles and messages use the colours of the Crown KOTH's trembling words.
They move only for clients whose resource pack carries the Watcher's text shader
(EnthusiaKOTH `resource-pack/crown-text`); everyone else sees still text.

| Choice | Message |
| --- | --- |
| Given to the Crown (kill) | {killer} gave {victim} to the Crown. |
| Still Warm (join) | {player} has come back. It was still warm. |
| Not Far (leave) | {player} has gone. Not far. |

## Challenge titles

Each row is one qualifying public KOTH milestone. Its **single** earned claim
delivers the title and unlocks all three choices, not three more challenges.

| Title | Wins | Independent rival sides | UTC days | Personal scoring |
| --- | ---: | ---: | ---: | ---: |
| First Ascent | 1 | 1 | 1 | 2m |
| Contender | 5 | 3 | 3 | 30m |
| Warzone Veteran | 25 | 10 | 14 | 3h |

Use `/koth challenges` for the active arena and contribution rules and
`/koth claims` to redeem. Each win must pass protection, the scoring-share
threshold and at least 120 seconds of personal scoring and independent
opposition. The KOTH owner can require more. Its default DISTINCT profile
requires 1/2/3 different hills, while SHARED accepts any eligible hill.
The menu no longer hard-codes DISTINCT on servers using SHARED. This change
does not enable either track, register commands or change permissions.

In the existing kill slot, choose one effect or none. Rimefall breaks into six falling snow rays. Ember Sigil traces a low ring of fire and lifts three sparks. Black Banner winds two dark ink ribbons upward. All three stay at the site of the kill, never following the player. A confirmed PvP death with the killer as the lethal source (including a projectile owner) triggers the selected effect anywhere, not just at the end of a KOTH. A stale killer on an environmental death, suicide, cancellation, or hidden participant does not trigger it.

The animation lasts 8–10 ticks with 20–24 unforced particles per viewer in total. Up to four overlapping animations can play for up to 12 visible viewers each within 16 blocks. Existing sessions stop on reload or disable. Verify with an ordinary player, a nearby observer and a distant observer, including a teleport or mid-animation visibility change. There is no system-wide trail or death-effect change.

Emberwake and Last Light are selected by the player who dies. Each kill-message slot has one selection. Standard Breaker remains available to Contender owners. Beneath the Ice reads “{killer} sent {victim} beneath the ice.” in aqua and gray, using the same event and the actual two player names. Earning it does not replace another choice, emit a second line, or restore a suppressed death message.

**Isolated acceptance first.** Both settings under koth-collection in config.yml default to false. Test enabled first with pack-fonts false. The plugin registers definitions in memory, without rewriting the deployed cosmetics, entitlement or reward catalogs. Any conflicting tag/effect ID or missing required category withholds the collection. Verify kothBundleAvailable for all three against the actual service instance. Do not add unlocks to a rank, wildcard permission or entitlement source.

Use an ordinary player and a non-owner. Confirm a durable `KOTH_TAG` claim unlocks only the matching effects (three per title), a second claim does not duplicate them, relog preserves the selection, revocation prevents its use, and a hidden or suppressed player emits no collection effects. Verify the existing chat owner and join-message toggle respect an opted-in arrival line. Never overwrite a muted death/join message. Check /tags, /cosmetics and /rewards through normal command filtering; no new command is registered here.

For Java pack rendering, only enable pack-fonts after verifying named resources enthusia:koth/germaniaone, enthusia:koth/medievalsharp and enthusia:koth/unifrakturcook on the client. Without that switch the same text and gradients are used with the default font. The existing bounded animation renderer drives the colors without new tasks. Check all nameplate and chat surfaces plus Bedrock before rollout. If the pack is not available, leave pack-fonts false.

To pause new rewards turn off the KOTH companion first. Keep the catalog installed so existing players can use their titles and redeem pending awards. Removing the catalog hides these definitions but does not delete the player ledger.
