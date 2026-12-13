package org.enthusia.tags.rewards;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.Test;

class VaultPreviewTest {
    interface TestEconomy {
        boolean isEnabled();
    }

    @Test
    void absentReplacedOrDisabledServiceCannotAdvertiseRewards() throws Exception {
        var hook = new VaultHook();
        assertFalse(hook.isCurrentProvider());
        var economy = mock(TestEconomy.class);
        var owner = mock(Plugin.class);
        var manager = mock(ServicesManager.class);
        var original = new RegisteredServiceProvider<>(TestEconomy.class, economy, ServicePriority.Normal, owner);
        var replacement = new RegisteredServiceProvider<>(TestEconomy.class, mock(TestEconomy.class),
            ServicePriority.Highest, owner);
        // Use the same reflective contract as Vault without requiring it on the unit-test classpath.
        set(hook, "economyClass", TestEconomy.class);
        set(hook, "economy", economy);
        when(owner.isEnabled()).thenReturn(true);
        when(economy.isEnabled()).thenReturn(true);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServicesManager).thenReturn(manager);
            when(manager.getRegistration(TestEconomy.class)).thenReturn(original);
            assertTrue(hook.isCurrentProvider());
            when(manager.getRegistration(TestEconomy.class)).thenReturn(null);
            assertFalse(hook.isCurrentProvider());
            when(manager.getRegistration(TestEconomy.class)).thenReturn(replacement);
            assertFalse(hook.isCurrentProvider());
            when(manager.getRegistration(TestEconomy.class)).thenReturn(original);
            when(owner.isEnabled()).thenReturn(false);
            assertFalse(hook.isCurrentProvider());
            when(owner.isEnabled()).thenReturn(true);
            when(economy.isEnabled()).thenReturn(false).thenThrow(new IllegalStateException("stopped"));
            assertFalse(hook.isCurrentProvider());
            assertFalse(hook.isCurrentProvider());
            assertTrue(hook.isAvailable(), "the preview must never rebind or reset the claim provider");
        }
    }

    private static void set(VaultHook hook, String key, Object value) throws ReflectiveOperationException {
        var field = VaultHook.class.getDeclaredField(key);
        field.setAccessible(true);
        field.set(hook, value);
    }
}
