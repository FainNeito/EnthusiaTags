package org.enthusia.tags.rewards;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.enthusia.tags.EnthusiaTagsPlugin;
import org.enthusia.tags.Messages;
import org.enthusia.tags.TagService;
import org.junit.jupiter.api.Test;

class PrivateRewardCommandTest {
    @Test void directOpenCannotRevealUnearnedReward() {
        var plugin = mock(EnthusiaTagsPlugin.class);
        when(plugin.getName()).thenReturn("EnthusiaTags"); when(plugin.namespace()).thenReturn("enthusiatags");
        var tags = mock(TagService.class); when(tags.getPlugin()).thenReturn(plugin);
        var service = mock(RewardService.class); when(service.isAvailable()).thenReturn(true);
        var secret = new RewardDefinition("private", "Private", List.of(), Material.PAPER, List.of(), List.of(), "misc", RewardCompletionMode.LATCHED).withHiddenUntilEarned(true);
        when(service.getRewards()).thenReturn(Map.of("private", secret));
        var player = mock(Player.class); when(service.canReveal(player, secret)).thenReturn(false);
        var command = new RewardsCommand(service, tags, mock(Messages.class), plugin);
        command.onCommand(player, mock(Command.class), "rewards", new String[]{"open", "private"});
        verify(player, never()).openInventory(any(org.bukkit.inventory.Inventory.class));
        verify(player).sendMessage(net.kyori.adventure.text.Component.text("Unknown reward."));
    }

    @Test void guideIsOptInPermissionAwareAndNeverReplacesTheKothRoute() {
        var plugin = mock(EnthusiaTagsPlugin.class);
        when(plugin.getName()).thenReturn("EnthusiaTags");
        when(plugin.namespace()).thenReturn("enthusiatags");
        var config = new org.bukkit.configuration.file.YamlConfiguration();
        when(plugin.getConfig()).thenReturn(config);
        var tags = mock(TagService.class);
        when(tags.getPlugin()).thenReturn(plugin);
        var service = mock(RewardService.class);
        when(service.isAvailable()).thenReturn(true);
        var player = mock(Player.class);
        when(player.isOnline()).thenReturn(true);
        var handler = new RewardsCommand(service, tags, mock(Messages.class), plugin);
        var command = mock(Command.class);
        String[] base = {""};
        String[] choices = {"guide", ""};
        when(player.hasPermission("enthusia.tags.rewards")).thenReturn(true);
        assertEquals(List.of("retryitems", "koth"), handler.onTabComplete(player, command, "rewards", base));
        config.set("rewards.guide.enabled", true);
        assertEquals(List.of("retryitems", "koth", "guide"), handler.onTabComplete(player, command, "rewards", base));
        assertEquals(List.of("build", "social", "combat"), handler.onTabComplete(player, command, "rewards", choices));
        assertEquals(List.of("challenges", "claims", "results"),
            handler.onTabComplete(player, command, "rewards", new String[]{"koth", ""}));
        handler.onCommand(player, command, "rewards", new String[]{"guide", "build", "extra"});
        when(player.hasPermission("enthusia.tags.rewards")).thenReturn(false);
        assertTrue(handler.onTabComplete(player, command, "rewards", choices).isEmpty());
        handler.onCommand(player, command, "rewards", new String[]{"guide", "build"});
        verify(service, never()).previewGuideGold(any(), any());
        verify(service, never()).claimAsync(any(Player.class), any(RewardDefinition.class));
        verify(player, never()).openInventory(any(org.bukkit.inventory.Inventory.class));
        verify(plugin, never()).reloadAllFiles();
    }
}
