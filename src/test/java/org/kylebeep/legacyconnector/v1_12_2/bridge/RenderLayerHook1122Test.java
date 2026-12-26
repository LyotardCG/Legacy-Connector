package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites;

/**
 * The hook a connected-texture coremod puts first in {@code Block.canRenderInLayer} has its place, and without one a block keeps its own layer.
 */
class RenderLayerHook1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A hook as coremods write it: null leaves the answer to the block. */
    public static Boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        return layer == BlockRenderLayer.TRANSLUCENT ? Boolean.TRUE : null;
    }

    @Test
    void aHookThatAnswersWithABoxedBooleanBinds() throws Exception {
        var modsField = org.kylebeep.legacyconnector.core.LegacyMods.class.getDeclaredField("MODS");
        modsField.setAccessible(true);
        @SuppressWarnings("unchecked")
        var mods = (List<org.kylebeep.legacyconnector.core.LegacyModRecord>) modsField.get(null);
        var previous = new java.util.ArrayList<>(mods);
        var meta = new com.google.gson.JsonObject();
        meta.addProperty("modernId", "test");
        var rec = new org.kylebeep.legacyconnector.core.LegacyModRecord("1.12.2", "test", RenderLayerHook1122Test.class.getName(), null, null, meta);
        rec.mainClass = RenderLayerHook1122Test.class;
        try {
            mods.clear();
            mods.add(rec);
            Class<?> listedType = Class.forName(CoremodSites.class.getName() + "$Listed");
            var make = listedType.getDeclaredConstructors()[0];
            make.setAccessible(true);
            Object listed = make.newInstance("x#head", RenderLayerHook1122Test.class.getName().replace('.', '/'), "canRenderInLayer",
                    "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/BlockRenderLayer;)Ljava/lang/Boolean;", "");
            var bind = CoremodSites.class.getDeclaredMethod("bind", listedType, Class[].class, boolean.class, Class.class, String.class);
            bind.setAccessible(true);
            assertTrue(bind.invoke(null, listed, new Class<?>[] {IBlockState.class, BlockRenderLayer.class}, false, Boolean.class, null) != null);
        } finally {
            mods.clear();
            mods.addAll(previous);
        }
    }

    @Test
    void withoutAHookTheBlocksOwnLayerCounts() {
        assertEquals("terrain layers of a block", labelOf(CoremodSites1122.RENDER_LAYER));
        assertTrue(CoremodSites1122.renderLayer(true, null, BlockRenderLayer.SOLID));
        assertFalse(CoremodSites1122.renderLayer(false, null, BlockRenderLayer.TRANSLUCENT));
        Block block = new Block(Material.ROCK);
        assertTrue(block.canRenderInLayer(null, BlockRenderLayer.SOLID));
        assertFalse(block.canRenderInLayer(null, BlockRenderLayer.TRANSLUCENT));
    }

    /** A 1.8.9 to 1.10.2 block overrides the form without a state; the hook's site does not get past it. */
    @Test
    void aBlockThatOverridesTheOldFormKeepsItsAnswer() {
        Block block = new Block(Material.ROCK) {
            @Override
            public boolean canRenderInLayer(BlockRenderLayer layer) {
                return layer == BlockRenderLayer.CUTOUT;
            }
        };
        assertTrue(block.canRenderInLayer(null, BlockRenderLayer.CUTOUT));
        assertFalse(block.canRenderInLayer(null, BlockRenderLayer.SOLID));
    }

    private static String labelOf(CoremodSites.Site site) {
        try {
            var label = CoremodSites.Site.class.getDeclaredField("label");
            label.setAccessible(true);
            return (String) label.get(site);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
