package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.joml.Vector3f;
import org.kylepitcock.legacyconnector.mixin.ClientExtensionsManagerAccess;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ClientCalls1165;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165;

/**
 * A mod's own block renderer dispatcher that overrides Forge 36's {@code renderFluid} (1.16 {@code renderLiquid(pos, level, consumer, fluid)}) under a
 * section mesher that draws fluids itself (Sodium): 1.16's chunk rebuild called the dispatcher for every fluid, and the vanilla section compile still
 * does ({@code renderLiquid}, bridged to the override), but such a mesher never asks the dispatcher. It asks NeoForge's per-fluid client hook
 * {@code IClientFluidTypeExtensions.renderFluid(fluidState, level, pos, consumer, blockState)} instead, and leaves out its own draw when that answers
 * true; Minecraft's {@code renderLiquid} asks the same hook first.
 *
 * <p>While such a dispatcher is installed, every fluid type's client extension is wrapped (the wrapper answers every other method from the original).
 * Asked from outside Minecraft's {@code renderLiquid} (another mesher), the hook calls the dispatcher's {@code renderLiquid} with the fluid's layer set,
 * which reaches the mod's override; where the override hands the fluid to Minecraft's own draw (its parent dispatcher, a {@code super} call), that draw
 * is left out and the hook answers false, so the mesher draws the fluid as before. Asked from Minecraft's {@code renderLiquid} (the vanilla compile, or
 * the override's own {@code super} call), it is the original hook. Values only replace existing entries of the map, on the render thread.
 */
public final class DispatcherFluids1165 {
    private DispatcherFluids1165() {}

    private static boolean installed;
    private static boolean wrapped;
    /** Depth of Minecraft's own {@code renderLiquid} body on this thread ({@code BlockRenderDispatcherLiquidMixin}). */
    private static final ThreadLocal<int[]> MINECRAFTS = ThreadLocal.withInitial(() -> new int[1]);
    /** Set while the hook runs a mod's dispatcher: [0] the hook is active, [1] the dispatcher handed the fluid to Minecraft's draw. */
    private static final ThreadLocal<boolean[]> HOOK = ThreadLocal.withInitial(() -> new boolean[2]);

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, e -> wrapWhenOwned());
    }

    public static void enterMinecrafts() {
        MINECRAFTS.get()[0]++;
    }

    public static void exitMinecrafts() {
        MINECRAFTS.get()[0]--;
    }

    /** Once a dispatcher with its own 1.16 {@code renderFluid} is the game's, every fluid type's client extension is wrapped (render thread). */
    private static void wrapWhenOwned() {
        if (wrapped) return;
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        if (dispatcher == null || !ClientCalls1165.ownsRenderLiquid(dispatcher)) return;
        wrapped = true;
        Map<FluidType, IClientFluidTypeExtensions> map = ClientExtensionsManagerAccess.legacyconnector$fluidTypeExtensions();
        // existing keys only: their values change in place (no rehash under the meshing threads reading the map)
        for (Map.Entry<FluidType, IClientFluidTypeExtensions> entry : map.entrySet()) {
            if (!(entry.getValue() instanceof Wrapped)) entry.setValue(new Wrapped(entry.getValue()));
        }
    }

    /** The hook: a mesher outside Minecraft's {@code renderLiquid} asks; answers whether the mod's dispatcher drew the fluid itself. */
    static boolean hook(IClientFluidTypeExtensions original, FluidState fluid, BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer, BlockState state) {
        boolean[] hook = HOOK.get();
        if (MINECRAFTS.get()[0] > 0) {
            if (!hook[0]) return original.renderFluid(fluid, level, pos, consumer, state);
            // the mod's dispatcher handed the fluid to Minecraft's draw: the mesher draws it (its own fluid renderer)
            hook[1] = true;
            return true;
        }
        if (hook[0]) return original.renderFluid(fluid, level, pos, consumer, state);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        if (dispatcher == null || !ClientCalls1165.ownsRenderLiquid(dispatcher)) return original.renderFluid(fluid, level, pos, consumer, state);
        hook[0] = true;
        hook[1] = false;
        RenderType layer = Render1165.enterRenderLayer(ItemBlockRenderTypes.getRenderLayer(fluid));
        try {
            dispatcher.renderLiquid(pos, level, consumer, state, fluid);
        } finally {
            Render1165.setRenderLayer(layer);
            hook[0] = false;
        }
        if (!hook[1]) return true;
        // Minecraft's part: the original hook, then the mesher's own draw unless that hook drew it
        return original.renderFluid(fluid, level, pos, consumer, state);
    }

    /** A fluid type's client extension, answered by the original except for the render hook. */
    private record Wrapped(IClientFluidTypeExtensions original) implements IClientFluidTypeExtensions {
        @Override
        public boolean renderFluid(FluidState fluidState, BlockAndTintGetter getter, BlockPos pos, VertexConsumer vertexConsumer, BlockState blockState) {
            return hook(original, fluidState, getter, pos, vertexConsumer, blockState);
        }

        @Override
        public int getTintColor() {
            return original.getTintColor();
        }

        @Override
        public ResourceLocation getStillTexture() {
            return original.getStillTexture();
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return original.getFlowingTexture();
        }

        @Override
        public ResourceLocation getOverlayTexture() {
            return original.getOverlayTexture();
        }

        @Override
        public ResourceLocation getRenderOverlayTexture(Minecraft mc) {
            return original.getRenderOverlayTexture(mc);
        }

        @Override
        public void renderOverlay(Minecraft mc, PoseStack poseStack) {
            original.renderOverlay(mc, poseStack);
        }

        @Override
        public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
            return original.modifyFogColor(camera, partialTick, level, renderDistance, darkenWorldAmount, fluidFogColor);
        }

        @Override
        public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance,
                FogShape shape) {
            original.modifyFogRender(camera, mode, renderDistance, partialTick, nearDistance, farDistance, shape);
        }

        @Override
        public ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return original.getStillTexture(state, getter, pos);
        }

        @Override
        public ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return original.getFlowingTexture(state, getter, pos);
        }

        @Override
        public ResourceLocation getOverlayTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return original.getOverlayTexture(state, getter, pos);
        }

        @Override
        public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return original.getTintColor(state, getter, pos);
        }

        @Override
        public int getTintColor(FluidStack stack) {
            return original.getTintColor(stack);
        }

        @Override
        public ResourceLocation getStillTexture(FluidStack stack) {
            return original.getStillTexture(stack);
        }

        @Override
        public ResourceLocation getFlowingTexture(FluidStack stack) {
            return original.getFlowingTexture(stack);
        }

        @Override
        public ResourceLocation getOverlayTexture(FluidStack stack) {
            return original.getOverlayTexture(stack);
        }
    }
}
