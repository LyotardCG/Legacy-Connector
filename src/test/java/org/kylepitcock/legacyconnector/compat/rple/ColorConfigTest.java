package org.kylepitcock.legacyconnector.compat.rple;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ColorConfigTest {
    private static final String FILE = """
            {
              "palette": {"default:lava": "0xF80", "light_value:7": "0x777", "mine:broken": "0xFFFF"},
              "brightness": {
                "Mod:lamp": "default:lava",
                "Mod:lamp:3": "0x0F0",
                "Mod:grey": "light_value:7",
                "Mod:grey2": "light_value:12",
                "minecraft:stone": "light_value:0",
                "minecraft:torch": "0xFC8",
                "Mod:unknown": "default:nothing",
                "Mod:lamp:x": "0x0F0",
                "lamp": "0x0F0",
                "Mod:long": "0xFF8800"
              },
              "translucency": {"Mod:glass:14": "0xF00"}
            }""";

    @Test
    void readsPaletteNamesLightValuesAndHex() {
        BlockColors.Table t = ColorConfig.parse(FILE, false);
        assertEquals(0xF80, t.brightness.get("Mod:lamp").base());
        assertEquals(0x0F0, t.brightness.get("Mod:lamp").at(3));
        assertEquals(0xF80, t.brightness.get("Mod:lamp").at(4));
        assertEquals(0x777, t.brightness.get("Mod:grey").base());
        assertEquals(0xCCC, t.brightness.get("Mod:grey2").base()); // not in the file's palette
        assertEquals(0, t.brightness.get("minecraft:stone").base());
        assertEquals(0xF00, t.translucency.get("Mod:glass").at(14));
        assertEquals(BlockColors.NONE, t.translucency.get("Mod:glass").at(13));
        assertEquals(5, t.unreadable); // the palette's broken color and four entries
        assertFalse(t.brightness.containsKey("Mod:unknown"));
    }

    @Test
    void theDumpsVanillaLightLevelsAreNoColors() {
        BlockColors.Table t = ColorConfig.parse(FILE, true);
        assertFalse(t.brightness.containsKey("minecraft:stone"));
        assertEquals(0xFC8, t.brightness.get("minecraft:torch").base());
        assertEquals(0x777, t.brightness.get("Mod:grey").base());
    }

    @Test
    void missingPartsAndBrokenFiles() {
        assertEquals(0, ColorConfig.parse("{}", false).brightness.size());
        assertThrows(RuntimeException.class, () -> ColorConfig.parse("[1]", false));
        assertThrows(RuntimeException.class, () -> ColorConfig.parse("{\"palette\": ", false));
    }

    @Test
    void aBlocksColorsComeFromOneSource() {
        BlockColors.Table first = ColorConfig.parse("{\"brightness\": {\"A:a:1\": \"0x100\"}}", false);
        BlockColors.Table second = ColorConfig.parse("{\"brightness\": {\"A:a\": \"0x200\", \"A:b\": \"0x300\"}}", false);
        first.fillFrom(second);
        assertEquals(BlockColors.NONE, first.brightness.get("A:a").base());
        assertEquals(0x300, first.brightness.get("A:b").base());
        second.removeAll(first);
        assertEquals(0, second.brightness.size());
    }
}
