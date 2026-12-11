# KOTH collection (off by default)

The collection is an optional companion to the KOTH tag-only track. It does not judge matches, scan historical wins, grant permissions, give combat stats, or select anything for the player. The plugin only makes matching effects available after the existing Tags store confirms ownership of the tag for that UUID. Equipping a different title does not revoke the effects. A broad cosmetic permission is not an earned tag.

| Durable tag | Optional effects in the existing Cosmetics menu |
| --- | --- |
| koth_first_ascent | Rimefall (snowflake kill particles), Summit Call (arrival message) |
| koth_contender | Emberwake (small flames on death), Standard Breaker (kill message) |
| koth_veteran | Black Banner (ink kill particles), Last Light (gold flecks on death), Beneath the Ice (kill message) |

Rimefall and Black Banner trigger at the victim on a player kill, not at the end of a KOTH. Emberwake and Last Light are selected by the player who dies. Each kill-message slot has one selection. Standard Breaker remains available to Contender owners. Beneath the Ice reads “{killer} sent {victim} beneath the ice.” in aqua and gray, using the same event and the actual two player names. Earning it does not replace another choice, emit a second line, or restore a suppressed death message.

**Isolated acceptance first.** Both settings under koth-collection in config.yml default to false. Test enabled first with pack-fonts false. The plugin registers definitions in memory, without rewriting the deployed cosmetics, entitlement or reward catalogs. Any conflicting tag/effect ID or missing required category withholds the collection. Verify kothBundleAvailable for all three against the actual service instance. Do not add unlocks to a rank, wildcard permission or entitlement source.

Use an ordinary player and a non-owner. Confirm a durable TAG claim unlocks only the matching effects (two, two, three), a second claim does not duplicate them, relog preserves the selection, revocation prevents its use, and a hidden or suppressed player emits no collection effects. Verify the existing chat owner and join-message toggle respect an opted-in arrival line. Never overwrite a muted death/join message. Check /tags, /cosmetics and /rewards through normal command filtering; no new command is registered here.

For Java pack rendering, only enable pack-fonts after verifying named resources enthusia:koth/germaniaone, enthusia:koth/medievalsharp and enthusia:koth/unifrakturcook on the client. Without that switch the same text and gradients are used with the default font. The existing bounded animation renderer drives the colors without new tasks. Check all nameplate and chat surfaces plus Bedrock before rollout. If the pack is not available, leave pack-fonts false.

To pause new rewards turn off the KOTH companion first. Keep the catalog installed so existing players can use their titles and redeem pending awards. Removing the catalog hides these definitions but does not delete the player ledger.
