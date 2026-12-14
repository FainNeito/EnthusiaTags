package org.enthusia.tags.cosmetics;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.enthusia.tags.EnthusiaTagsPlugin;
import org.enthusia.tags.Messages;
import org.enthusia.tags.PerformanceMonitor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrivateCosmeticsTest {
    private final CosmeticsService service = new CosmeticsService(mock(EnthusiaTagsPlugin.class),
        mock(Messages.class), mock(PerformanceMonitor.class));

    static List<CosmeticDefinition> entries() throws Exception {
        var config = new YamlConfiguration();
        try (var input = new InputStreamReader(PrivateCosmeticsTest.class.getResourceAsStream("/cosmetics.yml"),
                StandardCharsets.UTF_8)) {
            config.load(input);
        }
        var result = new ArrayList<CosmeticDefinition>();
        var catalog = config.getConfigurationSection("cosmetics");
        for (String id : catalog.getKeys(false)) {
            var row = catalog.getConfigurationSection(id);
            result.add(new CosmeticDefinition(id, row.getString("name"), row.getString("category"),
                CosmeticType.valueOf(row.getString("type")), Material.PAPER,
                row.contains("particle") ? Particle.valueOf(row.getString("particle")) : null,
                row.contains("item") ? Material.valueOf(row.getString("item")) : null, null,
                row.getString("message"), row.getString("permission"), row.getInt("count"),
                row.getDouble("spread"), row.getDouble("speed"), row.getDouble("radius")));
        }
        return result;
    }

    @Test void presenceAliasesAndMessageStylesAreResolvedWithoutPublicEvents() {
        var join = new CosmeticDefinition("join", "Join", "join", CosmeticType.JOIN_MESSAGE, Material.PAPER, null,
            null, null, "<green>+</green> {prefix}{player} #00b9e8has spawned in.", null, 0, 0, 0, 0);
        var line = CosmeticSample.message(CosmeticsService.messageExample(join,"Winter"));
        var serializer = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
        assertEquals("+ Winter has spawned in.", serializer.serialize(line));
        assertEquals("Red\nWhite", serializer.serialize(CosmeticSample.message("&#ff0000Red\n&fWhite")));
        for (String id : List.of("join","quit","kill_message")) {
            var sample = CosmeticSample.original(id, "Winter");
            assertTrue(serializer.serialize(sample).contains("Vanilla example"));
            assertTrue(sample.children().getLast() instanceof net.kyori.adventure.text.TranslatableComponent);
        }
    }

    @Test void noEquipmentOrWorldEffectsWhenRenderingStraightArcAndDoubleSpiral() throws Exception {
        var player = mock(org.bukkit.entity.Player.class);
        var world = mock(org.bukkit.World.class);
        var site = new org.bukkit.Location(world, 0, 71, 0);
        var across = new org.bukkit.util.Vector(1,0,0);
        for (var effect : entries()) {
            if (!EnumSet.of(CosmeticType.TRAIL_PARTICLE, CosmeticType.TRAIL_SPIRAL,
                    CosmeticType.PROJECTILE_TRAIL).contains(effect.getType())) continue;
            for (int frame = 0; frame < 16; frame++) CosmeticSample.trailFrame(player, effect, site, across, frame);
        }
        verify(player, times(32)).spawnParticle(eq(Particle.DRAGON_BREATH), any(org.bukkit.Location.class),
            anyInt(), anyDouble(), anyDouble(), anyDouble(), anyDouble(), eq(1.0f));
        verify(player, times(560)).spawnParticle(any(), any(org.bukkit.Location.class),
            anyInt(), anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(player, never()).performCommand(anyString());
        verifyNoMoreInteractions(player);
        verifyNoInteractions(world);
    }

    @Test void archivedParticleAliasMapsToModernNameAndInvalidDataDoesNotPlay() {
        assertEquals(Particle.TOTEM_OF_UNDYING, service.parseParticle("TOTEM", "test"));
        assertEquals(Particle.TOTEM_OF_UNDYING, service.parseParticle("totem_of_undying", "test"));
        assertFalse(service.canPreview(new CosmeticDefinition("broken","Broken","trail", CosmeticType.TRAIL_PARTICLE,
            Material.PAPER, Particle.ITEM, null, null, null, null, 1, .1, .1, .1)));
    }

    @Test void eachBundledChoiceHasAPrivateSample() throws Exception {
        var all = entries();
        assertTrue(all.size() >= 98);
        assertEquals(EnumSet.allOf(CosmeticType.class), EnumSet.copyOf(all.stream().map(CosmeticDefinition::getType).toList()));
        assertEquals(List.of(), all.stream().filter(c -> !service.canPreview(c)).map(CosmeticDefinition::getId).toList());
    }
}
