package org.enthusia.tags.cosmetics;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class KillItemTest {
    @Test void usesTheLethalItemWithoutInterpretingRenamesOrGuessingIndirectKills() {
        Player killer = mock(Player.class);
        DamageSource source = mock(DamageSource.class);
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(source.getCausingEntity()).thenReturn(killer);
        when(source.getDirectEntity()).thenReturn(killer);
        when(killer.getInventory()).thenReturn(inventory);
        var held = item("Sword");
        when(inventory.getItemInMainHand()).thenReturn(held);
        assertEquals("Hit using [Sword].", render(source, killer));
        assertEquals("Hit &7using &f[Sword]&7.", KillItem.preview("Hit."));
        when(held.isEmpty()).thenReturn(true);
        assertEquals("Hit.", render(source, killer));
        AbstractArrow arrow = mock(AbstractArrow.class);
        doReturn(item("&cBow")).when(arrow).getWeapon();
        when(source.getDirectEntity()).thenReturn(arrow);
        assertEquals("Hit using [&cBow].", render(source, killer));
        Trident trident = mock(Trident.class);
        doReturn(item("Storm")).when(trident).getItemStack();
        when(source.getDirectEntity()).thenReturn(trident);
        assertEquals("Hit using [Storm].", render(source, killer));
        when(source.getCausingEntity()).thenReturn(null);
        assertEquals("Hit.", render(source, killer));
    }

    private static ItemStack item(String name) {
        var stack = mock(ItemStack.class);
        when(stack.effectiveName()).thenReturn(Component.text(name));
        return stack;
    }

    private static String render(DamageSource source, Player killer) {
        return PlainTextComponentSerializer.plainText().serialize(KillItem.render("Hit.", source, killer));
    }
}
