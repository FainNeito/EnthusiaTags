# Permission reward settlement

- REQ-CMD-001: WHEN a configured reward grants a permanent, positive, global user permission in the supported form THE SYSTEM SHALL address the claimant's UUID, wait for LuckPerms to acknowledge saving, and verify the exact direct permanent node before finalizing the reward.
- REQ-CMD-002: IF an arbitrary console command may have been dispatched THEN THE SYSTEM SHALL retain an unresolved action for staff verification and SHALL NOT automatically replay it or treat the dispatcher result as delivery.
- REQ-CMD-003: IF proof is unavailable after a permission mutation THEN THE SYSTEM SHALL retain the outstanding action for review. A staff-imposed explicit global deny SHALL NOT be removed.

Existing saved configurations and action fingerprints are preserved: the six bundled `lp user %player% permission set <literal-node> true` commands are recognized without migrating the YAML or invalidating the ledger. No username command fallback runs when LuckPerms is missing. Neither inherited, wildcard, temporary, negated nor context-specific nodes prove that the configured direct permanent grant persisted. The provider's save future is the persistence acknowledgment; the following UUID load/direct-node inspection is an additional readback, not a separate storage implementation.

Other configured commands (including custom music-disc commands) can still be invoked once. A player sees the existing reconciliation status rather than a false success; staff must verify the actual item or provider result before recording delivered or approving an explicit retry through the existing reward reconciliation workflow. A server restart never triggers redispatch of uncertain work. If a generic command is part of a multi-action reward, later actions wait for resolution. An offline/disconnected player before console invocation is a definite no-attempt.

**Historical limit:** previously finalized records were created under the old semantics, and are not proof of a LuckPerms write or a physical item. No historic claim is automatically revoked or reissued. Investigate specific reports by claimant UUID, look up the original action fingerprint/receipt, and verify with the provider before correction.

**Verification:** `RewardCommandDeliveryTest` exercises all six bundled permissions, successful and failed saves, wrong UUID, missing/contextual/temporary/denied readbacks, existing cached nodes, ambiguous dispatch and a file-backed SQLite restart without repeated execution. Live permission/backing-store and player experience acceptance remain separate.
