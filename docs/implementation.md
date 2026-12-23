# Implementation and safety boundaries

## Layer Dependency Rules

domain <- application <- infrastructure

New pure policy code belongs in `org.enthusia.tags.advancements.domain` and uses Java standard-library types only. Application orchestration may depend on domain; Bukkit, SQL, provider APIs and the existing legacy reward/cosmetics packages are infrastructure. Legacy packages are not relocated in this migration. New provider adapters must not expose database connections or issue rewards from the rendering layer.

## Forbidden Domain Annotations

```yaml
forbidden: []
```

## Persistence

T-1128: ProviderRewardTracker is the single owner of the four existing read-only asynchronous bridges. It runs independently of the optional native renderer and shares its cached progress/celebrations with NativeAdvancementController. Only current-session verified observations from enabled providers enter RewardService.observeProviderProgress. The JDK-only ProviderRewardEvidence allowlist recognizes the existing38 milestone keys; completion monotonically raises the corresponding advancement_reward counter to at least1 in loaded reward state. Existing flush/unload persistence owns durability. Unavailable evidence stays unavailable for unearned supported counters; earned counters and administrator-owned unrelated keys remain intact. No claim, money transfer, delivery ledger write, provider schema change or direct provider database write occurs in this adapter.

Plugin reload fences observations before reward reload. Join/quit and exact Player-instance checks reject stale sessions; pending loads retry on the next tracker tick. Reader paths and enablement remain startup settings. This reconciles PR27's tracking seam only: its distinct-correspondent mail policy, catalog recovery and renderer filtering are not imported. Existing mail counting, reward catalogs, layouts, PR15 single-node/Diary behavior, Melody ownership and exact custom sounds remain unchanged. No new visual layout or asset is introduced; reward-state correction uses the existing menu. Runtime/Java/Bedrock/Discord acceptance and manual claim testing remain separate from source verification.

Only additive schema changes. Preserve reward_claims, reward_unlocks and existing action IDs/fingerprints. Gold ownership is per challenge and IP (one account owns all its gold components), atomically serialized by the storage executor and protected by a database uniqueness constraint. Delivery and withholding remain per action. Legacy whole-challenge IP reservations remain read-only evidence for the new claim path. A terminal withheld component records an explicit reason rather than pretending money was deposited. Failed verification must not become permanent withheld status. Gold limits must cover retries, overflow delivery and admin recovery, not merely the first click.

## Presentation

T-1125 supersedes the two-card provider/claim presentation in T-1120. NativeMilestonePresentation is an infrastructure view built after layout: only valid, one-count, single CUSTOM_COUNTER advancement_reward criteria with a registered provider are aliases. The provider remains visible and owns notifications; reward details are appended, maximum verified alias/provider progress is projected silently, and descendant references are redirected. Stable reward IDs, provider IDs, reward definitions, storage, claims, payouts and /rewards access remain unchanged. Disabled providers and custom additional/greater criteria keep independent cards. Filtering at delivery handles notifications queued before a tree rebuild. Titles are not a deduplication key. No domain dependency, new scheduler, SQL or payout operation is added.

Dear Diary uses WRITABLE_BOOK with nexo:diary_book, matching the installed physical diary. The previous shipped enthusia:advancement/diary model name resolves to that physical model; arbitrary custom names are honored. An explicitly blank/null model opts into legacy PAPER/CMD. Named mode intentionally omits the colliding shared PAPER selector. The exact renderer API retains itemModel through layout, native display and the full cloned Discord ItemStack. Actual resource-pack rendering and Java/Bedrock/Discord acceptance remain separate. No pack or production configuration is changed here.

Forgotten Melody has one celebration owner when EnthusiaHolidays is enabled:
Holidays celebrates `holidays/forgotten_melody`; Tags silently projects its
`watcher_melody` claim node. The native notification adapter filters only that
stable reward ID using RewardCelebrationOwnership. It does not filter by title,
change reward eligibility, counters, claims, payouts or stored progress. Without
Holidays, Tags retains its normal celebration. No renderer API change, schema
migration, additional scheduler or per-tick I/O is introduced. Custom setups
using a different reward ID or bypassing Holidays' configured advancement grant
require their own announcement ownership configuration; this fix targets the
shipped cross-plugin contract.

Reward categories may specify `parent` and `tags` in rewards.yml. Root categories and direct children are paged in the existing 54-slot inventory; Back follows the parent chain. Invalid or cyclic chains fail configuration validation. Catalog tag items show descriptions and cached ownership with no claim action; EnthusiaHolidays remains the award owner. The existing holiday catalog installs missing definitions, preserves custom crown assets and text, and uses bold Pumpkin Hunter defaults; version 7 migration adds bold to existing Hunter names without replacing their colors. Item rendering remains limited to the visible page.

EnthusiaTags remains authoritative. Native advancement progress is a rebuildable projection. Historical reconciliation is silent; live completion is celebrated once. Native advancement criteria do not invoke reward commands. Existing claim UI remains accessible because vanilla advancement clicks are not an ordinary server-side claim interface. Missing dependencies disable the projection without disabling claims.

## Presence integration

Use a supported per-viewer integration point after RoseChat visibility filtering and before original message delivery. Original means abstaining from replacement, not reconstructing a guessed default. Preserve selections until quit message delivery has completed. Never broadcast a replacement outside the owner plugin's audience.

## Warzone Duels statistics bridge

The opt-in bridge reads the enabled WarzoneDuels plugin's `stats.yml` off-thread every five seconds. It never writes that file or accesses Tags reward tables. A strict parser requires explicit nonnegative wins and best-win-streak fields per UUID; a failed snapshot is omitted, not zero. Absence of a UUID in a valid complete snapshot proves zero history; absence of the file does not. Initial observations (including after reconnect/restart) wait for a read started after joining and are silent; later threshold crossings celebrate once per online session. Known progress never regresses during a session. An interrupted server may lose a toast, never replay payments. Existing WarzoneDuels statistics include party victories; these achievements use that same definition of a win, not guild membership. Source support is verified against the local WarzoneDuels 1.0.3 checkout; incompatible schemas fail closed.

Nine milestones ship: first win, five-win best streak and 50 wins use existing statistics; valid challenges, captured-spoils withdrawals, mutual draws, challenger custom-rules wins, restricted-mobility wins and low-health wins use six durable event counters. A missing optional advancements section is accepted for legacy rows, but a present scalar or list rejects the whole snapshot. Thirteen harder milestones were added later (REQ-1180 through REQ-1186); a damaged row now withholds only that player, while an unreadable file or player ID still rejects the snapshot. Titles for them are opt-in, see duels-collection.md. No monetary rewards are configured. Guild-war champion and spectator-betting achievements remain deferred; their completion is not inferred from ordinary wins or participant wagers. Enable/disable requires a server restart.

## Verification and rollout

SPEAR cycles: spec, prove (behavioral red), engine (green), architecture, refine. Record test commands and results per task. Validate existing databases through temporary SQLite fixtures, concurrency/restart/recovery tests, then produce a local test artifact only after package verification. Staging must check the actual Paper/client versions, logo pack, toast timing, RoseChat visibility and restart behavior. No live approval can be inferred from unit tests.

## Reward browser source recovery (T-945)

This isolated source recovery starts from canonical main 28048ca and recovers the preserved candidate reward browser, not supporter entitlement ownership, tag/cosmetic menus, configuration migrations or provider reward definitions. RewardMenuState stores transient browser state; RewardMenuModel adapts existing platform-bearing reward definitions/evaluations into presentation rows. These remain in the legacy infrastructure package, with no new domain persistence/payment policy. Formatting/items remain Paper adapters; RewardService supplies verified immutable observations and exclusively owns claims, IP/Gold enforcement, action fingerprints, queued delivery and reconciliation.

The browser restores the category dashboard, ready view, filters, name/progression/closest sorts, playtime grouping, paging and focused goal highlighting. Refresh updates status without moving the visible reward IDs, except explicit navigation or manual refresh. Missing evidence is represented by OptionalLong.empty rather than zero. Existing manual /rewards open navigation and holder compatibility constructors remain available for the guide; no new commands or permissions are added.

Holder-owned slot actions control clicks. Player items and PDC metadata are not accepted as actions. Bottom clicks, shift/double/offhand/number-key operations and right-click claims are cancelled without executing. Ordinary interactions are deferred one tick, single-flight per view, and recheck session identity, permission, service, current inventory and current slot action. Claims delegate to the current configured RewardDefinition through RewardService; per-player/reward guards release on every completion or failure. Result callbacks abstain for a new Player session and do not reopen a closed or different inventory. Existing inventory-close queued-item retry remains intact. Tags/cosmetics shortcuts enforce their existing command permissions.

One owner-scoped refresh timer operates only while the reward service is available and only for owned open views, using existing cached main-thread progress and no added SQL/provider reads. Plugin disable explicitly closes the menu, cancels refresh and clears transient guards. GUI render duration/item metrics are preserved from the candidate. No database schemas, payout amounts, reward identifiers, claims, ownership or resource-pack models are changed.

Verification includes actual two-case baseline interaction failures, delivery-state/unknown-progress policy tests, real focused inventory rendering and stable refresh slots, deferred stale-session/permission/view/slot rejection, ordinary claim delegation, failure guard cleanup and lifecycle cancellation. Full existing storage/IP/lifecycle/companion checks remain mandatory. This branch is independent of provider/guide source recovery; release must reconcile all required branches and remaining supporter/menu source gaps before a production-equivalent build. Live Java/Bedrock paging, focus, refresh, claim/withholding/queued/review states, effective permissions and provider failure acceptance remain separate. No deployment or client acceptance is implied.

Collection menus share the production 54-slot frame and 21-entry content grid through CollectionMenuLayout. Owned tags sort by id; cosmetics retain Original-first ordering and permission/selection checks. Navigation is next-tick and checks current holder/permission; top-only interaction and drag cancellation prevent inventory items being interpreted as buttons. KOTH uses an optional owner-bound Bukkit adapter and a server-side dashboard action; no progress or payout authority crosses into Tags.

T-970: Production category names/icons are bundled defaults. Existing reward catalogs remain administrator-owned. AdvancementCategories performs presentation-only grouping from advancement_reward provider keys, with Commend mapped from reputation and mixed/unknown providers retained under Other Advancements. No stored reward category, criterion, action, payout or claim ID changes. Focused links open leaf groups; Ready remains global. Parent navigation uses existing server-side holder actions. Nested default traversal now reads the current section rather than repeating root keys.

T-980 supersedes the simplified collection presentation: restore production TagMenu/CosmeticsMenu and holder state from preserved production source, verified against unique-mail-test.1 binary APIs and user screenshots. Tags retains All/Legacy/Supporter/Advancement-Event filters, preview at 17, Rewards45, Cosmetics47, Page49, Clear51, Close53; Cosmetics retains dashboard category slots19/21/23/25/29/31/33 and production header/navigation/help. Additional custom cosmetic categories page seven at a time. Preview requires admin permission at render/toggle and cannot equip or clear. Inventory handlers read the real top slot, reject unsupported clicks, defer actions one tick and recheck online/view/use permission. Existing tag ownership and cosmetic permission/selection services remain authoritative. CollectionSources is read-only metadata from existing entitlements.yml or bundled menu-sources.yml definitions, with holiday event classification; it introduces no grants, storage schema or qualification engine. Existing reward browser and provider catalogs remain unchanged.

T-1120: presentation-only composition after provider node assembly; scoped item-model metadata avoids the shared PAPER selector. Existing fixed layouts, node keys, rewards and persistence remain authoritative. Preview and in-game acceptance are separate gates.

## Tag ownership loading

T-1140 keeps persisted tag ownership authoritative. Presentation reads return transient empty data while loading, without caching it as verified ownership. Successful snapshots alone enter the cache. Failed reads stay retryable; successful empty snapshots remain cached. A load attempt is installed before attaching its callback, and only the currently registered attempt may publish or remove pending work. Unload and blocking replacement invalidate older attempts. Grant and revoke operations wait for loaded ownership; selection changes reject unavailable ownership without writing a placeholder. Cache publication and pending-load transitions share a short lock; storage operations, future completion and platform refresh run outside it. Existing suppression, private visibility, reward claims, providers, schema and economic rules remain unchanged. Eleven service-boundary regressions and the full 332-test suite pass on hosted CI; production trigger and native client acceptance remain separate. See docs/evidence/tag-loading-recovery.md.

## T-1159: private cosmetic previews

The default Tags filter still lists owned titles. Its Preview Tags spyglass opens the public catalog without granting staff mode. Normal right-click reads an immutable sample bound to a server-side slot; a stale view, missing permission, hidden source or replaced definition stops playback. Only ordinary left-click reaches equip or claim logic. See [scope, verification and limitations](evidence/private-cosmetic-previews.md).

## T-1161: cosmetic milestone upgrades and tap-safe previews

Legacy and current migration paths reserve existing reward IDs using the same case folding as the runtime loader. The milestone importer also reserves literal cosmetic grants, even on private or disabled cards, before copying eligible actions. Runtime source hints require a public card, available criteria and an available complete action list. This does not change who may claim.

The public tag catalog is read-only. Cosmetic and reward lists expose a dedicated spyglass control for ordinary taps, separate from equipment and claim controls. Preview playback rechecks the active holder, player, slot and current definition; the reward list also rechecks mode before running a queued click. Existing right-click sampling remains available. Holiday summary counts use the set of visible descendant categories over the existing snapshot, without expanding the actual list or changing the Ready filter.

## First Light 2027

The Holidays companion owns the four real midnight windows. It writes a UUID receipt before projecting the fixed counter into Tags. The receipt is authoritative if Tags is temporarily unavailable or an attendee is offline. Claiming is not attendance. The existing Enthusia tab shows a single permanent goal below the other holiday entries. The existing /rewards path to Holidays > New Year 2027 has two previews and one claim button. The claim uses the existing persisted TAG actions. Neither tag nor either presence message is automatically equipped.

The optional Daybreak join and Afterglow quit templates require the completed claim, both persisted event tags, the ordinary cosmetics permission, and the existing visibility checks. RewardTracker retains the actual claim until MONITOR, after presence rendering. The existing admin-supplied definitions and the normal messages are not replaced. No API change to the Advancements companion, new permission, or public command is required. The paired Java pack supplies stylized text; literal text is the fallback.

First Light migration respects existing reward IDs regardless of case. Both New Year tags retain their configured spelling on disk for installation and edits, but expose lowercase IDs to the claim ledger. The cosmetics loader reserves even invalid operator-defined IDs. Each unavailable built-in produces a warning without disabling the other style. Reward cards and native advancement tooltips resolve their optional bonuses from those built-in definitions, not matching IDs or stale saved copy. Reloading does not rewrite administrator text or turn a custom message into an event unlock.

## Release-fork unique mail reconciliation

ExpressStatsReader imports the reviewed canonical PR26 implementation at111154b: distinct case-normalized other correspondents, delivery acknowledgment, return isolation, optional museum-table exclusion and static bound read-only SQL. The fork's existing reward ownership, holiday menu and renderer pins are unchanged. Historical rows may be unavailable after provider retention; no lifetime ledger is invented and already-earned rewards are not revoked. Consumer fixtures cannot establish provider/client staging acceptance.

Express provider cross-check: Enthusia-Express 704682c uses an INTEGER PRIMARY KEY for mail.id, mapart_submissions.mail_id references that key, and confirms delivered packages with delivery_pending=0. Museum claims can rewrite the mailbox owner, so filtering by sender/recipient alone is not sufficient. The reader retains its selected-session query and current evidence boundary; the legacy schema path does not require a museum table.

## Opt-in retention guide (T-1171)

Only the existing public `/rewards` command gains a path selector. `rewards.guide.enabled` defaults to false. The guide reads at most 16 configured IDs per path, skips unavailable, hidden, interrupted, unsupported and in-flight rewards, and supplies current bundled fallback goals when optional social or duel rewards have not been installed. The fork retains its own catalog: no historical provider payouts, tags, schema bumps, automatic grants or new permissions.

A non-monetary choice needs no ledger read. Gold previews use the existing network-ownership lookup on the storage worker, with at most eight queued or active reads, one outstanding recommendation per player and a three-second timeout. They never reserve, retry or pay. Completion checks the same connection, permission, generation, reward identity and evidence before displaying a result. The existing focused menu rechecks its own access and delivery policy.

Release gate: on both proxy and backend, verify the public rewards root permits guide, its three path arguments and focused navigation for ordinary players. The archived Velocity configuration explicitly allows rewards with no subcommand restriction; a fresh isolated CommandWhitelist fixture is not proof of current live configuration. Never add admin or reload entries. Check the live route separately before opting in.

## Retention presentation (T-1172)

Daily and guide messages share a small Adventure palette. Body text is cream (#FFF6E0), commands and available actions bright gold (#FFCF1F), softer emphasis pale and amber gold (#F2D887 and #EDC330), quiet states muted copper (#AD914B) and warnings peach (#FFD0C6). Crimson (#C0261D) is reserved for small ornaments. On the light chest canvas (#C6C6C6), only the daily inventory title uses deep crimson (#962019) for at least 4.5:1 contrast. Dark-backed chat and lore retain their gold highlights. The guide uses fallback colors on configured descriptions and names; explicit author colors and decorations win. No configuration or reward-definition rewrite is required.

## Rewards preview return (T-1174)

The reward browser, tag catalog and cosmetic collections call `TagService.previewMenu` after validating the click on the server thread. The menu owner rebuilds the original page, filter, sort and preview mode from current data. It never replays a click or dispatches a command. The guarded transitions suppress pending item retries. A newer preview supersedes an older one. Intervening inventories or commands, teleport, damage, death, logout, reload, lost access and a busy cursor prevent an unwanted reopen.

`TagService.previewTags` still renders through `sampleFrame` using the configured tag line, player name and Adventure formatting. A visible KOTH sample also sends the identical first frame to the viewer's chat once. Animation remains on the action bar. No other tag gets a new chat message.

Pair this with the KOTH menu change for returns from the KOTH challenge and classic reward views. There is no new command, setting, permission, asset, or storage migration. Private Leaf 26.3 protocol checks used two non-op players: normal and touch previews, page two, sorted and filtered results, interrupted previews and viewer-only KOTH samples. These are not native-client visual checks.
