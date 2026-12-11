package org.enthusia.tags.rewards;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keep saved command definitions and ledger fingerprints stable; recognize only exact positive, global grants. */
final class RewardCommandDelivery {
    private static final Pattern LITERAL_GRANT = Pattern.compile(
        "lp user (?:%player%|\\{player\\}) permission set ([a-z0-9_-]+(?:\\.[a-z0-9_-]+)*) true");

    private RewardCommandDelivery() {}

    record Result(boolean delivered, boolean review, String evidence) {
        static Result verified(String message) { return new Result(true, false, message); }
        static Result held(String message) { return new Result(false, true, message); }
        static Result notAttempted(String message) { return new Result(false, false, message); }
    }
    @FunctionalInterface interface PermissionGranter { Result grant(UUID id, String node); }
    @FunctionalInterface interface Console { Boolean dispatch(String command) throws Exception; }

    private static String findLiteralGrant(String template) {
        // Preserve the original ASCII grammar; Unicode lowercasing must not turn invalid input into a grant.
        if (template.chars().anyMatch(character -> character > 0x7f)) return null;
        Matcher grant = LITERAL_GRANT.matcher(template.toLowerCase(Locale.ROOT));
        return grant.matches() ? grant.group(1) : null;
    }

    static Result execute(UUID player, String name, String template, PermissionGranter granter, Console console) {
        String permittedNode = findLiteralGrant(template);
        if (permittedNode != null) {
            // Never fall back to the console if the provider is absent or incompatible.
            try { return granter.grant(player, permittedNode); }
            catch (LinkageError | RuntimeException ex) {
                return Result.held("LuckPerms grant unavailable or uncertain; verify before reconciliation");
            }
        }
        try {
            Boolean accepted = console.dispatch(template.replace("{player}", name).replace("%player%", name));
            if (accepted == null) return Result.notAttempted("Player disconnected before console invocation");
            return Result.held("Bukkit dispatch returned " + accepted
                + "; external effect unverified. Do not replay without evidence.");
        } catch (Exception | LinkageError ex) {
            return Result.held("Console dispatch outcome uncertain (" + ex.getClass().getSimpleName() + ")");
        }
    }
}
