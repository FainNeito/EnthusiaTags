# Daily connection checks for issue 569

## Requirement and plan

When the configured household limit is active, require a usable address before a daily claim can proceed. Give the player a retry message without identifying another account. Keep disabled limits, sibling groups and the existing date and account checks intact.

## Review and verification

At 5b679bf the reminder suppressed a missing address, but claimOffThread skipped enforcement and DailyIpStorage.reserve returned true for a blank value. The new SQLite regression initially failed with 43 other daily tests passing. Enforce the configured check on claims and reject missing addresses at reservation and preview. Reconnect with a valid address to retry.

Java 25 compiled the daily package and its direct source dependencies against Paper 26.2. All 44 daily tests passed. An isolated service probe used a real temporary SQLite address store and mocked account storage and plugin. Missing and restricted connections stopped before account reservation. Valid retry and a disabled limit reached the ledger. The probe stopped before any economy operation.

No full Tags package build, live receipt audit or deployment. This demonstrates an unchecked path, not a duplicate credit. A live determination needs two completed ledger entries and matching credits for a single reset window. Preserve player privacy.
