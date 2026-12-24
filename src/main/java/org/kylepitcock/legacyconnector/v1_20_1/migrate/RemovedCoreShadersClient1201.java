package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/**
 * {@code GameRenderer.getBlockShader()} and {@code getNewEntityShader()} (1.17-1.19.4): the core programs of the {@code BLOCK} and {@code NEW_ENTITY}
 * vertex formats, which 1.20 removed with their getters. Mods drew models and textured quads in those formats with them; without a program the
 * draw shows nothing. Both programs multiplied the texture by the vertex colour and {@code ColorModulator}, with alpha blending (the program files'
 * {@code blend} block, which 1.20.5 dropped): the layer's programs {@code legacyconnector:block} and {@code legacyconnector:new_entity} do the same,
 * turning that blending on for their own draws.
 */
public final class RemovedCoreShadersClient1201 {
    private static volatile ShaderInstance block;
    private static volatile ShaderInstance newEntity;

    private RemovedCoreShadersClient1201() {}

    /** The registration on the mod bus ({@code Forge1201Client}). */
    public static void register(RegisterShadersEvent event) {
        block = null; // a resource reload closes the previous programs
        newEntity = null;
        load(event, "block", DefaultVertexFormat.BLOCK, loaded -> block = loaded);
        load(event, "new_entity", DefaultVertexFormat.NEW_ENTITY, loaded -> newEntity = loaded);
    }

    private static void load(RegisterShadersEvent event, String name, VertexFormat format, java.util.function.Consumer<ShaderInstance> sink) {
        try {
            event.registerShader(new PositionTexColorNormalShaderClient1201.Blending(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("legacyconnector", name), format), sink);
        } catch (IOException | RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Render").warn("Could not load the legacy {} shader", name, error);
        }
    }

    /**
     * The call row's helper for {@code getBlockShader()}: the program, or vanilla's solid block program (same format) when it did not load or while
     * an Iris shader pack replaces the core shaders ({@link LayerPrograms1201}).
     */
    public static ShaderInstance block() {
        return LayerPrograms1201.pick(block, GameRenderer::getRendertypeSolidShader);
    }

    /**
     * The call row's helper for {@code getNewEntityShader()}: the program, or vanilla's translucent entity program (same format) when it did not load
     * or while an Iris shader pack replaces the core shaders ({@link LayerPrograms1201}).
     */
    public static ShaderInstance newEntity() {
        return LayerPrograms1201.pick(newEntity, GameRenderer::getRendertypeEntityTranslucentShader);
    }
}
