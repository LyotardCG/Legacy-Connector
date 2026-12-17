package org.kylepitcock.legacyconnector.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.api.LegacySupport.Feature;
import org.kylepitcock.legacyconnector.api.LegacySupport.Level;

/** API 0.4: ore dictionary view, tool materials, inter-mod messages, with the shims' own data (no game, no mods). */
class Api04Test {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void apiVersionIsAtLeast04() {
        String[] v = LegacyApi.API_VERSION.split("\\.");
        assertTrue(Integer.parseInt(v[0]) > 0 || Integer.parseInt(v[1]) >= 4, LegacyApi.API_VERSION);
    }

    @Test
    void interModPhaseSitsBetweenDiscoveredAndRegistered() {
        List<LegacyPhase> order = List.of(LegacyPhase.values());
        assertEquals(List.of(LegacyPhase.NOT_STARTED, LegacyPhase.DISCOVERED, LegacyPhase.INTER_MOD, LegacyPhase.REGISTERED, LegacyPhase.LOAD_COMPLETE), order);
    }

    @Test
    void vanillaToolMaterialsOf1710() {
        List<LegacyToolMaterials.Material> list = LegacyToolMaterials.of(LegacyVersion.V1_7_10);
        assertTrue(list.size() >= 5, "five vanilla materials: " + list.size());
        assertEquals("WOOD", list.get(0).name());
        var iron = list.stream().filter(m -> m.name().equals("IRON")).findFirst().orElseThrow();
        assertEquals(2, iron.harvestLevel());
        assertEquals(250, iron.uses());
        assertEquals(6.0f, iron.efficiency());
        assertEquals(2.0f, iron.damage());
        assertEquals(14, iron.enchantability());
        var emerald = list.stream().filter(m -> m.name().equals("EMERALD")).findFirst().orElseThrow();
        assertEquals(1561, emerald.uses());
        assertNotNullStack(iron.repairItem());
        // the 1.4.7 to 1.6.4 versions run on the same enum
        assertEquals(list.size(), LegacyToolMaterials.of(LegacyVersion.V1_6_4).size());
    }

    @Test
    void vanillaToolMaterialsOf1122() {
        List<LegacyToolMaterials.Material> list = LegacyToolMaterials.of(LegacyVersion.V1_12_2);
        var diamond = list.stream().filter(m -> m.name().equals("DIAMOND")).findFirst().orElseThrow();
        assertEquals(3, diamond.harvestLevel());
        assertEquals(1561, diamond.uses());
        assertEquals(8.0f, diamond.efficiency());
        assertEquals(3.0f, diamond.damage());
        assertEquals(10, diamond.enchantability());
    }

    @Test
    void versionsWithoutTheConceptAnswerEmpty() {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.VB1_7_3, LegacyVersion.V1_20_1}) {
            assertTrue(LegacyToolMaterials.of(v).isEmpty(), v.id());
            assertTrue(LegacyOreDictionary.names(v).isEmpty(), v.id());
            assertTrue(LegacyOreDictionary.stacks("ingotIron", v).isEmpty(), v.id());
        }
        assertTrue(LegacyToolMaterials.of(null).isEmpty());
        assertTrue(LegacyOreDictionary.stacks(null, LegacyVersion.V1_7_10).isEmpty());
    }

    @Test
    void oreLookupsOfEmptyAndVanillaStacksAreEmpty() {
        assertTrue(LegacyOreDictionary.namesOf(ItemStack.EMPTY).isEmpty());
        assertTrue(LegacyOreDictionary.namesOf(null).isEmpty());
        assertTrue(LegacyOreDictionary.iconOf(ItemStack.EMPTY).isEmpty());
        assertTrue(LegacyOreDictionary.iconOf(null).isEmpty());
    }

    @Test
    void supportMatrixCoversTheNewFeatures() {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_4_7, LegacyVersion.V1_5_2, LegacyVersion.V1_6_4, LegacyVersion.V1_7_10, LegacyVersion.V1_2_5}) {
            for (Feature f : new Feature[] {Feature.ORE_DICTIONARY_VIEW, Feature.ORE_ICON, Feature.TOOL_MATERIALS, Feature.INTER_MOD_MESSAGES}) {
                assertTrue(LegacySupport.of(f, v).available(), f + " " + v);
            }
        }
        assertTrue(LegacySupport.of(Feature.ORE_DICTIONARY_VIEW, LegacyVersion.V1_12_2).available());
        assertEquals(Level.NO_OP, LegacySupport.of(Feature.ORE_ICON, LegacyVersion.V1_12_2).level());
        for (Feature f : new Feature[] {Feature.ORE_DICTIONARY_VIEW, Feature.TOOL_MATERIALS}) {
            assertFalse(LegacySupport.of(f, LegacyVersion.VB1_7_3).available(), f.name());
            assertFalse(LegacySupport.of(f, LegacyVersion.V1_20_1).available(), f.name());
        }
        assertEquals(Level.NOT_APPLICABLE, LegacySupport.of(Feature.INTER_MOD_MESSAGES, LegacyVersion.VB1_7_3).level());
    }

    @Test
    void imcWithoutTargetsOrAfterTheClosedPhaseIsNotDelivered() throws Exception {
        Class<?> cls = Class.forName("org.kylepitcock.legacyconnector.api.internal.ImcSender");
        var ctor = cls.getDeclaredConstructor();
        ctor.setAccessible(true);
        LegacyImc imc = (LegacyImc) ctor.newInstance();
        assertFalse(imc.send("NoSuchMod", "key", "value"), "unknown target");
        assertFalse(imc.send("NoSuchMod", "key", new net.minecraft.nbt.CompoundTag()));
        assertFalse(imc.send(null, "key", "value"));
        assertFalse(imc.send("NoSuchMod", "key", ItemStack.EMPTY));
        var close = cls.getDeclaredMethod("close");
        close.setAccessible(true);
        close.invoke(imc);
        assertFalse(imc.send("NoSuchMod", "key", "value"), "closed");
    }

    private static void assertNotNullStack(ItemStack s) {
        assertTrue(s != null, "a repair stack (EMPTY when the item is not bootstrapped)");
    }
}
