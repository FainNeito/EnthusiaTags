package org.enthusia.tags.cosmetics;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.inventory.ItemStack;

final class KillItem {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private KillItem() {}

    static String preview(String line) {
        return prefix(line) + "&f[Sword]" + punctuation(line);
    }

    private static String prefix(String line) {
        int end = line.length();
        if (end > 0 && ".!?".indexOf(line.charAt(end - 1)) >= 0) end--;
        return line.substring(0, end) + " &7using ";
    }

    private static String punctuation(String line) {
        return !line.isEmpty() && ".!?".indexOf(line.charAt(line.length() - 1)) >= 0
            ? "&7" + line.substring(line.length() - 1) : "";
    }

    static Component render(String line, DamageSource source, Player killer) {
        ItemStack item = weapon(source, killer);
        if (item == null || item.isEmpty()) return LEGACY.deserialize(line);
        // Keep renamed items out of the legacy parser and preserve localized item names.
        Component label = Component.text("[", NamedTextColor.WHITE)
            .append(item.effectiveName()).append(Component.text("]"));
        return LEGACY.deserialize(prefix(line)).append(label).append(LEGACY.deserialize(punctuation(line)));
    }

    private static ItemStack weapon(DamageSource source, Player killer) {
        if (source == null || !killer.equals(source.getCausingEntity())) return null;
        var direct = source.getDirectEntity();
        if (direct instanceof Trident trident) return trident.getItemStack();
        if (direct instanceof AbstractArrow arrow) return arrow.getWeapon();
        return killer.equals(direct) ? killer.getInventory().getItemInMainHand() : null;
    }
}
