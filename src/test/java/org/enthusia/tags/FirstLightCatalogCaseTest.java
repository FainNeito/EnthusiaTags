package org.enthusia.tags;

import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FirstLightCatalogCaseTest {
    @Test void mixedCaseTitlesKeepTheConfiguredKeyButResolveAgainstPersistedOwnership() throws Exception {
        var plugin = mock(EnthusiaTagsPlugin.class);
        var config = new YamlConfiguration();
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("holiday-name"));
        config.set("tags.First_LIGHT_2027.display-name", "Harbor");
        config.set("tags.First_LIGHT_2027.tag-text", "Harbor");
        config.set("tags.DAWN_2027.display-name", "Beacon");
        config.set("tags.DAWN_2027.tag-text", "Beacon");
        assertTrue(HolidayTagCatalog.ensureInstalled(plugin));
        assertFalse(config.contains("tags.first_light_2027"));
        assertFalse(config.contains("tags.dawn_2027"));
        assertFalse(HolidayTagCatalog.ensureInstalled(plugin));

        var tags = new TagService(plugin, mock(Messages.class), mock(PerformanceMonitor.class));
        var load = TagService.class.getDeclaredMethod("loadConfigTags");
        load.setAccessible(true);
        load.invoke(tags);
        var light = tags.getRegistry().get("first_light_2027");
        var dawn = tags.getRegistry().get("dawn_2027");
        assertEquals("first_light_2027", light.getId());
        assertEquals("dawn_2027", dawn.getId());
        assertEquals("Harbor", light.getTagText());
        assertEquals("Beacon", dawn.getTagText());
        assertNull(light.animation());
        assertNull(dawn.animation());

        assertTrue(tags.updateTagText("first_light_2027", "Lighthouse"));
        assertEquals("Lighthouse", config.getString("tags.First_LIGHT_2027.tag-text"));
        assertFalse(config.contains("tags.first_light_2027"));
    }
}
