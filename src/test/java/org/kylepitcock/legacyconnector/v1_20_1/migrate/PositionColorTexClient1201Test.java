package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.ShaderInstance;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 1.20.1's POSITION_COLOR_TEX: the layer's format keeps 1.20.1's element order, and its program is the layer's own, except while an Iris shader pack
 * replaces the core shaders (Iris 1.8: {@code MixinShaderInstance.iris$shouldSkipThis} skips every draw whose program is not its own
 * {@code ExtendedShader}/{@code FallbackShader} then, and answers its own for vanilla's getters): there the draw takes vanilla's beacon beam getter,
 * whose program starts with position, colour and uv in this order.
 */
class PositionColorTexClient1201Test {
    @Test
    void theFormatKeeps1201sOrder() {
        assertEquals(List.of(VertexFormatElement.POSITION, VertexFormatElement.COLOR, VertexFormatElement.UV0), PositionColorTexClient1201.FORMAT.getElements());
        assertEquals(List.of("Position", "Color", "UV0"), PositionColorTexClient1201.FORMAT.getElementAttributeNames());
    }

    /** A program object without GL (no constructor run): only its identity is checked. */
    private static ShaderInstance program() throws Exception {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return (ShaderInstance) ((sun.misc.Unsafe) f.get(null)).allocateInstance(ShaderInstance.class);
    }

    @Test
    void theLayersProgramDrawsOutsideAPacksLevelRender() throws Exception {
        ShaderInstance own = program(), vanilla = program();
        assertSame(own, LayerPrograms1201.choose(own, false, () -> vanilla));
    }

    @Test
    void underAPacksLevelRenderTheDrawTakesTheVanillaGetter() throws Exception {
        ShaderInstance own = program(), vanilla = program();
        assertSame(vanilla, LayerPrograms1201.choose(own, true, () -> vanilla), "Iris answers its own program for the getter");
        assertSame(vanilla, LayerPrograms1201.choose(null, false, () -> vanilla), "the program did not load");
    }
}
