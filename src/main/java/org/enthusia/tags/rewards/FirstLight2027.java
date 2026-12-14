package org.enthusia.tags.rewards;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/** Tags only accepts one provider signal. The existing claim ledger delivers the two permanent looks. */
final class FirstLight2027 {
    static final String ID = "first_light_2027";
    static final String COUNTER = "holidays:first_light_2027";

    private FirstLight2027() {}

    /** Replace only the old bundled promise, never arbitrary administrator text or the saved configuration. */
    static List<String> description(List<String> configured, List<String> bonuses) {
        var lines = new ArrayList<>(configured);
        lines.remove("&7Includes the Daybreak join and Afterglow leave messages.");
        lines.addAll(bonuses);
        return List.copyOf(lines);
    }

    static boolean owner(Plugin source, PluginManager manager) {
        return source != null && source == manager.getPlugin("EnthusiaHolidays") && source.isEnabled();
    }

    static boolean valid(List<RewardCriterion> rules, List<RewardAction> claims) {
        if (rules.size() != 1 || claims.size() != 2) return false;
        RewardCriterion rule = rules.getFirst();
        return rule.isValid() && rule.getType() == RewardCriterionType.CUSTOM_COUNTER
            && rule.getSourceType() == RewardSourceType.CUSTOM_COUNTER
            && COUNTER.equals(rule.getKey()) && rule.getAmount() == 1
            && claims.stream().allMatch(a -> a.isValid() && a.getType() == RewardActionType.TAG)
            && claims.stream().map(RewardAction::getValue).collect(Collectors.toSet()).equals(Set.of(ID, "dawn_2027"));
    }
}
