package org.kylepitcock.legacyconnector.v1_18_2.fluids;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * The client half of 1.18.2 fluid attributes: the hosted mods' fluid types get client extensions that ask their attributes (textures, tint), their
 * textures go into the block atlas (Forge 40 stitched every fluid's textures), and a view over another mod's fluid reads that fluid's extension.
 * On a dedicated server the view answers Forge 40's defaults (white, no textures).
 */
public final class FluidClient1182 {
    private FluidClient1182() {}

    private static boolean client() {
        return FMLEnvironment.dist.isClient();
    }

    static int tint(FluidType type, FluidStack stack) {
        if (!client()) return 0xFFFFFFFF;
        return stack == null ? Client.ext(type).getTintColor() : Client.ext(type).getTintColor(stack);
    }

    static int tintAt(FluidType type, BlockAndTintGetter world, BlockPos pos) {
        if (!client()) return 0xFFFFFFFF;
        return Client.ext(type).getTintColor(world.getFluidState(pos), world, pos);
    }

    static ResourceLocation still(FluidType type, FluidStack stack) {
        if (!client()) return null;
        return stack == null ? Client.ext(type).getStillTexture() : Client.ext(type).getStillTexture(stack);
    }

    static ResourceLocation flowing(FluidType type, FluidStack stack) {
        if (!client()) return null;
        return stack == null ? Client.ext(type).getFlowingTexture() : Client.ext(type).getFlowingTexture(stack);
    }

    static ResourceLocation overlay(FluidType type) {
        return client() ? Client.ext(type).getOverlayTexture() : null;
    }

    static int waterColor(BlockAndTintGetter world, BlockPos pos, int fallback) {
        if (!client() || world == null || pos == null) return fallback;
        return net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(world, pos) | 0xFF000000;
    }

    /** Client extensions of the registered types (the layer's {@code RegisterClientExtensionsEvent} listener). */
    public static void registerExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) {
        for (LegacyFluidType1182 type : Fluids1182.types()) e.registerFluidType(new Own(type.attributes()), type);
    }

    /** The textures of the registered types, for the block atlas. */
    public static void addTextures(Set<ResourceLocation> out) {
        for (LegacyFluidType1182 type : Fluids1182.types()) {
            try {
                type.attributes().getTextures().forEach(out::add);
            } catch (RuntimeException e) {
                // a mod's texture getter that needs a world: its default textures are in the block atlas through its blockstate models
            }
        }
    }

    private static final class Client {
        static net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions ext(FluidType type) {
            return net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(type);
        }
    }

    /** A hosted fluid type's client extension: every answer comes from the mod's attributes. */
    private static final class Own implements net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions {
        private final FluidAttributes1182 a;

        Own(FluidAttributes1182 a) {
            this.a = a;
        }

        @Override public int getTintColor() { return a.getColor(); }
        @Override public int getTintColor(FluidStack stack) { return a.getColor(stack); }
        @Override public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return a.getColor(getter, pos); }
        @Override public ResourceLocation getStillTexture() { return a.getStillTexture(); }
        @Override public ResourceLocation getStillTexture(FluidStack stack) { return a.getStillTexture(stack); }
        @Override public ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return a.getStillTexture(getter, pos); }
        @Override public ResourceLocation getFlowingTexture() { return a.getFlowingTexture(); }
        @Override public ResourceLocation getFlowingTexture(FluidStack stack) { return a.getFlowingTexture(stack); }
        @Override public ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return a.getFlowingTexture(getter, pos); }
        @Override public ResourceLocation getOverlayTexture() { return a.getOverlayTexture(); }
    }
}
