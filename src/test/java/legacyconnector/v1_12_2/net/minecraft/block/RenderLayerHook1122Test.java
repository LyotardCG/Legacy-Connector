package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.8.9 to 1.10.2 blocks override {@code canRenderInLayer(layer)}: the 1.12 question with a state must reach it. */
class RenderLayerHook1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static class OldGlass extends Block {
        OldGlass() { super(Material.GLASS); }
        @Override public boolean canRenderInLayer(BlockRenderLayer layer) { return layer == BlockRenderLayer.TRANSLUCENT; }
    }

    @Test
    void theFormWithoutAStateDecidesTheLayer() {
        var block = new OldGlass();
        assertTrue(block.canRenderInLayer(block.getDefaultState(), BlockRenderLayer.TRANSLUCENT));
        assertFalse(block.canRenderInLayer(block.getDefaultState(), BlockRenderLayer.SOLID));
    }
}
