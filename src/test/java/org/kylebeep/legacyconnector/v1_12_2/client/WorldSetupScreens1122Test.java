package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiCreateFlatWorld;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiCustomizeWorldScreen;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiFlatPresets;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreenCustomizePresets;
import legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorSettings;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatGeneratorInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The settings behind the "Customize" screens (the screens themselves need a client). */
class WorldSetupScreens1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Object read(Class<?> owner, Object of, String name) throws ReflectiveOperationException {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(of);
    }

    @Test
    void everyControlHasItsSetting() throws ReflectiveOperationException {
        Method get = GuiCustomizeWorldScreen.class.getDeclaredMethod("mcc$get", ChunkGeneratorSettings.Factory.class, int.class);
        Method set = GuiCustomizeWorldScreen.class.getDeclaredMethod("mcc$set", ChunkGeneratorSettings.Factory.class, int.class, Object.class);
        get.setAccessible(true);
        set.setAccessible(true);
        Map<?, ?> settings = (Map<?, ?>) read(GuiCustomizeWorldScreen.class, null, "SETTINGS");
        long fields = java.util.Arrays.stream(ChunkGeneratorSettings.Factory.class.getFields()).filter(f -> !java.lang.reflect.Modifier.isStatic(f.getModifiers()))
                .count();
        assertEquals(fields, settings.size());
        var s = new ChunkGeneratorSettings.Factory();
        for (Object id : settings.keySet()) {
            Object value = get.invoke(null, s, id);
            set.invoke(null, s, id, value instanceof Boolean on ? (Object) !on : (Object) 3.75F);
            assertEquals(value instanceof Boolean on ? (Object) !on : value instanceof Integer ? (Object) 3 : (Object) 3.75F, get.invoke(null, s, id), () -> "" + id);
        }
        assertEquals(3, s.coalMaxHeight);
        assertEquals(3, s.lapisSpread);
        assertFalse(s.useMansions);
        set.invoke(null, s, 188, 5.0F); // no control has this number
    }

    @Test
    void settingsGoThroughTheirText() {
        var screen = new GuiCustomizeWorldScreen(null, "{\"seaLevel\":70,\"useCaves\":false}");
        var s = ChunkGeneratorSettings.Factory.jsonToFactory(screen.saveValues());
        assertEquals(70, s.seaLevel);
        assertFalse(s.useCaves);
        screen.loadValues("");
        assertEquals(new ChunkGeneratorSettings.Factory(), ChunkGeneratorSettings.Factory.jsonToFactory(screen.saveValues()));
    }

    @Test
    void thePresetsOfCustomizedWorlds() throws ReflectiveOperationException {
        List<?> presets = (List<?>) read(GuiScreenCustomizePresets.class, null, "PRESETS");
        assertEquals(7, presets.size());
        Object water = presets.get(0), luck = presets.get(6);
        var s = (ChunkGeneratorSettings.Factory) read(water.getClass(), water, "settings");
        assertEquals(255, s.seaLevel);
        assertEquals(5000.0F, s.mainNoiseScaleZ);
        assertEquals(0.375F, s.biomeScaleOffset);
        s = (ChunkGeneratorSettings.Factory) read(luck.getClass(), luck, "settings");
        assertTrue(s.useLavaOceans);
        assertEquals(40, s.seaLevel);
        assertEquals(12.0F, s.stretchY);
    }

    @Test
    void theSuperflatPresets() throws ReflectiveOperationException {
        List<?> presets = (List<?>) read(GuiFlatPresets.class, null, "FLAT_WORLD_PRESETS");
        assertEquals(9, presets.size());
        String classic = (String) read(presets.get(0).getClass(), presets.get(0), "generatorInfo");
        assertEquals(FlatGeneratorInfo.getDefaultFlatGenerator().toString(), classic);
        String tunnels = (String) read(presets.get(1).getClass(), presets.get(1), "generatorInfo");
        FlatGeneratorInfo info = FlatGeneratorInfo.createFlatGeneratorFromString(tunnels);
        assertEquals(4, info.getFlatLayers().size());
        assertEquals(230, info.getFlatLayers().get(1).getLayerCount());
        assertEquals(5, info.getWorldFeatures().size());
        assertEquals(tunnels, new GuiCreateFlatWorld(null, tunnels).getPreset());
    }
}
