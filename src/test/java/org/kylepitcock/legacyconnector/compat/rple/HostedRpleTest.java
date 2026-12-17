package org.kylepitcock.legacyconnector.compat.rple;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_7_10.com.falsepattern.rple.api.common.ServerColorHelper;
import legacyconnector.v1_7_10.com.falsepattern.rple.api.common.color.DefaultColor;
import legacyconnector.v1_7_10.com.falsepattern.rple.api.common.color.LightValueColor;
import legacyconnector.v1_7_10.com.falsepattern.rple.api.common.event.BlockColorRegistrationEvent;
import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.Test;

class HostedRpleTest {
    @Test
    void colorMath() {
        short c = ServerColorHelper.RGB16FromRGBChannel4Bit(15, 8, 1);
        assertEquals(0xF81, c);
        assertEquals(15, ServerColorHelper.lightValueFromRGB16(c));
        assertEquals(0, ServerColorHelper.lightOpacityFromRGB16(c));
        assertEquals(0x07E, ServerColorHelper.RGB16OpacityTranslucentSwap(c));
        assertEquals(-1, ServerColorHelper.RGB16OpacityTranslucentSwap((short) -1));
        assertEquals(0x999, LightValueColor.fromVanillaLightValue(9).rgb16());
        assertEquals(0x333, LightValueColor.fromVanillaLightOpacity(12).rgb16());
        assertEquals("light_value:9", LightValueColor.LIGHT_VALUE_9.paletteColorName());
        assertEquals("default:light_blue", DefaultColor.LIGHT_BLUE.paletteColorName());
    }

    /** Handler shaped like a mod's: subscribes on FML's common bus and registers by id, by meta, with named and plain colors. */
    public static final class ModHandler {
        @SubscribeEvent
        public void colors(BlockColorRegistrationEvent event) {
            event.registry().colorizeBlock("Mod:lamp").brightness(DefaultColor.RED).apply();
            event.registry().colorizeBlock("Mod:lamp:3").brightness(0x0F0).translucency((short) 0xF0F).apply();
            event.registry().colorizeBlock("not an id").brightness(0xFFF).apply();
            for (int i = 0; i < 4; i++) event.registry().colorizeBlock("Mod:loop:" + i).brightness(i * 0x111).apply(); // computed while loading
        }
    }

    @Test
    void registrationEventRunsTheModsCodeAndTakesRplesPalette() {
        FMLCommonHandler.instance().bus().register(new ModHandler());
        BlockColors.Table t = HostedRple.postRegistrations(Map.of("RED", 0xE11));
        assertEquals(0xE11, DefaultColor.RED.rgb16()); // the user's RPLE jar wins over the layer's own value
        assertEquals(0xE11, t.brightness.get("Mod:lamp").base());
        assertEquals(0x0F0, t.brightness.get("Mod:lamp").at(3));
        assertEquals(0xF0F, t.translucency.get("Mod:lamp").at(3));
        assertEquals(0x333, t.brightness.get("Mod:loop").at(3));
        assertEquals(1, t.unreadable);
        assertEquals(t, HostedRple.postRegistrations(Map.of())); // posted once
    }
}
