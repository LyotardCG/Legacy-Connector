package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_16_5.client.Skulls1165;

/**
 * 1.14's skull renderer: {@code renderSkull(x, y, z, side, rotation, type, profile, destroyStage, animation)} was a method of the renderer (static since
 * 1.15), which mods override for heads of their own and call on the game's {@code instance}.
 */
public final class Skulls1144 {
    private Skulls1144() {}

    /** A 1.14.4 renderer with its own {@code renderSkull}. */
    public interface OldSkull {
        void renderSkull(float x, float y, float z, Direction side, float rotation, SkullBlock.Type type, GameProfile profile, int destroyStage, float animation);
    }

    private static SkullBlockRenderer instance;

    /** {@code SkullBlockRenderer.instance}, the renderer the game drew skull items with. */
    public static SkullBlockRenderer instance() {
        if (instance == null) instance = new SkullBlockRenderer(Renderers1144.context());
        return instance;
    }

    /** The 1.21.1 {@code render} of a renderer with an old {@code renderSkull}: what 1.14's {@code render(te, ...)} read from the block, for the override. */
    public static void render(Object renderer, BlockEntity blockEntity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = blockEntity.getBlockState();
        if (!(renderer instanceof OldSkull old) || !(state.getBlock() instanceof AbstractSkullBlock block)) return;
        Direction side = block instanceof WallSkullBlock ? state.getValue(WallSkullBlock.FACING) : null;
        float rotation = 22.5F * (side != null ? (2 + side.get2DDataValue()) * 4 : state.getValue(SkullBlock.ROTATION));
        SkullBlockEntity skull = blockEntity instanceof SkullBlockEntity s ? s : null;
        GameProfile profile = skull == null || skull.getOwnerProfile() == null ? null : skull.getOwnerProfile().gameProfile();
        float animation = skull == null ? 0.0F : skull.getAnimation(partialTicks);
        Render1144.posed(renderer, pose, buffers, light, () -> old.renderSkull(0.0F, 0.0F, 0.0F, side, rotation, block.getType(), profile, -1, animation));
    }

    /** {@code renderer.renderSkull(...)}: a mod's override, else the game's skull at (x, y, z) in the matrix the mod set up. */
    public static void renderSkull(Object renderer, float x, float y, float z, Direction side, float rotation, SkullBlock.Type type, GameProfile profile,
            int destroyStage, float animation) {
        if (renderer instanceof OldSkull old) old.renderSkull(x, y, z, side, rotation, type, profile, destroyStage, animation);
        else superRenderSkull(renderer, x, y, z, side, rotation, type, profile, destroyStage, animation);
    }

    /** {@code super.renderSkull(...)} of such an override. */
    public static void superRenderSkull(Object renderer, float x, float y, float z, Direction side, float rotation, SkullBlock.Type type, GameProfile profile,
            int destroyStage, float animation) {
        Render1144.emit(x, y, z, (pose, buffers, light) -> Skulls1165.renderSkull(side, rotation, type, profile, animation, pose, buffers, light));
    }

    /** {@code super.init(dispatcher)} of a renderer that extends one of the game's: its context brought the dispatcher when it was built. */
    public static void superInit(Object renderer, BlockEntityRenderDispatcher dispatcher) {}
}
