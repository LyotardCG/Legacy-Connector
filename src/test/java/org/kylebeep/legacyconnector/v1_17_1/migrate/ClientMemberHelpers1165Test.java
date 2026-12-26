package org.kylebeep.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.world.level.material.MapColor;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_19_2.migrate.ClientMisc1192;

/** The helpers of the rows ClientMemberRows1165Test (loader) checks answer what 1.16.5 to 1.19.2 did. */
class ClientMemberHelpers1165Test {
    /** 1.17's shades were 180, 220, 255 and 135 of 255 for 0 to 3, 220 for anything else, packed as ABGR; the empty colour is 0. */
    @Test
    void aShadeByNumberIsTheOldOne() {
        int[] factor = {180, 220, 255, 135};
        for (int b = -1; b <= 4; b++) {
            int f = b >= 0 && b <= 3 ? factor[b] : 220;
            int c = MapColor.GRASS.col;
            int expected = 0xFF000000 | ((c & 255) * f / 255) << 16 | ((c >> 8 & 255) * f / 255) << 8 | (c >> 16 & 255) * f / 255;
            assertEquals(expected, Misc1171.calculateRgbColor(MapColor.GRASS, b), "brightness " + b);
            assertEquals(0, Misc1171.calculateRgbColor(MapColor.NONE, b), "brightness " + b);
        }
    }

    @Test
    void aListedLanguageIsSelectedByItsCodeAndAnUnknownOneChangesNothing() {
        LanguageManager manager = new LanguageManager("xx_test", language -> {});
        ClientMisc1192.setSelected(manager, null);
        assertEquals("xx_test", manager.getSelected());
        ClientMisc1192.setSelected(manager, new LanguageInfo("nowhere", "none", false));
        assertEquals("xx_test", manager.getSelected());
        ClientMisc1192.setSelected(manager, manager.getLanguage("en_us"));
        assertEquals("en_us", manager.getSelected());
        LanguageInfo own = ClientMisc1192.newLanguage("en_us", "here", "mine", false);
        ClientMisc1192.setSelected(manager, own);
        org.junit.jupiter.api.Assertions.assertSame(own, ClientMisc1192.getSelected(manager));
        manager.setSelected("xx_test");
        assertEquals("English", ClientMisc1192.getSelected(manager).name(), "a code that is not listed is the default language");
        assertEquals(java.util.Locale.of("en", "us"), org.kylebeep.legacyconnector.v1_16_5.migrate.ClientCalls1165.javaLocale(own));
    }

    /** {@code LanguageManager.onResourceManagerReload} of 1.19.2: the listed language of the code, else American English. */
    @Test
    void aReloadTakesTheListedLanguageOrEnglish() throws Exception {
        LanguageManager manager = new LanguageManager("en_us", language -> {});
        LanguageInfo listed = ClientMisc1192.newLanguage("de_de", "mine", "mine", false), unlisted = ClientMisc1192.newLanguage("xx_yy", "Region", "Name", true);
        for (LanguageInfo own : new LanguageInfo[] {listed, unlisted}) {
            ClientMisc1192.setSelected(manager, own);
            org.junit.jupiter.api.Assertions.assertSame(own, ClientMisc1192.getSelected(manager));
            LanguageInfo english = new LanguageInfo("US", "English", false), german = new LanguageInfo("Deutschland", "Deutsch", false);
            org.kylebeep.legacyconnector.Allocated.set(manager, LanguageManager.class, "languages", java.util.Map.of("en_us", english, "de_de", german)); // as a reload does
            org.junit.jupiter.api.Assertions.assertSame(own == listed ? german : english, ClientMisc1192.getSelected(manager));
        }
    }
}
