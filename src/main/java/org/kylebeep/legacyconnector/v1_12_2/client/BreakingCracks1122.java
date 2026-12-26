package org.kylebeep.legacyconnector.v1_12_2.client;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.lang.reflect.Field;
import java.util.SortedSet;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityChest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.world.level.BlockGetter;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockEntity;

/**
 * The cracks of a 1.12.2 block with a tile entity while it is broken. 1.12.2 asked twice: {@code TileEntity.canRenderBreaking} keeps the cracks off
 * the block's model, and {@code hasCustomBreakingProgress} of the block has the tile entity's renderer called once more, with the stage, to draw
 * them itself. A renderer that is not asked for cracks shows none; the game puts them on whatever a block entity renderer draws.
 */
public final class BreakingCracks1122 {
    private static final Field PROGRESS = progressField();

    private BreakingCracks1122() {}

    private static Field progressField() {
        try {
            Field f = LevelRenderer.class.getDeclaredField("destructionProgress");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Whether the model of the block there shows no cracks: its tile entity draws them, or wants none. */
    public static boolean modelStaysWhole(BlockGetter level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Legacy1122BlockEntity be)) return false;
        TileEntity te = be.legacy();
        try {
            return te != null && te.canRenderBreaking();
        } catch (RuntimeException | LinkageError e) {
            RenderErrors1122.report("asking a tile entity for its cracks " + te.getClass().getName(), e);
            return false;
        }
    }

    /** How far the block there is broken (0-9), -1 for not at all. */
    @SuppressWarnings("unchecked")
    private static int stage(BlockPos pos) {
        if (PROGRESS == null) return -1;
        try {
            var all = (Long2ObjectMap<SortedSet<BlockDestructionProgress>>) PROGRESS.get(Minecraft.getInstance().levelRenderer);
            SortedSet<BlockDestructionProgress> there = all.isEmpty() ? null : all.get(pos.asLong());
            return there == null || there.isEmpty() ? -1 : there.last().getProgress();
        } catch (IllegalAccessException e) {
            return -1;
        }
    }

    /** The stage a tile entity's renderer is called with: its own block's, and for the half of a double chest that draws both, the other half's. */
    static int stage(TileEntity te) {
        BlockPos pos = te.getPos().mcc$modern();
        int own = stage(pos);
        if (!(te instanceof TileEntityChest chest)) return own;
        if (chest.adjacentChestXNeg != null || chest.adjacentChestZNeg != null) return -1;
        if (chest.adjacentChestXPos != null) own = Math.max(own, stage(pos.east()));
        if (chest.adjacentChestZPos != null) own = Math.max(own, stage(pos.south()));
        return own;
    }

    static boolean drawnByRenderer(TileEntity te) {
        IBlockState state = te.hasWorld() ? te.getWorld().getBlockState(te.getPos()) : null;
        return state != null && state.getBlock().hasTileEntity(state) && state.hasCustomBreakingProgress();
    }

    /** The buffers without the crack overlay the game wraps around them for a block that is being broken. */
    static MultiBufferSource withoutOverlay(MultiBufferSource buffers, boolean breaking) {
        if (!breaking || buffers instanceof MultiBufferSource.BufferSource) return buffers;
        return Minecraft.getInstance().renderBuffers().bufferSource();
    }

    /** Runs {@code draw} in the state RenderGlobal.preRenderDamagedBlocks set: twice source times destination, a little in front of the block. */
    static void draw(MultiBufferSource buffers, Runnable draw) {
        if (buffers instanceof MultiBufferSource.BufferSource drawn) drawn.endBatch();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.SRC_COLOR,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 0.5F);
        GlStateManager.doPolygonOffset(-1.0F, -10.0F);
        GlStateManager.enablePolygonOffset();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableAlpha();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            draw.run();
        } finally {
            // the buffers are drawn while the offset is on
            legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator.mcc$reset();
            if (buffers instanceof MultiBufferSource.BufferSource drawn) drawn.endBatch();
            GlStateManager.disableAlpha();
            GlStateManager.doPolygonOffset(0.0F, 0.0F);
            GlStateManager.disablePolygonOffset();
            GlStateManager.enableAlpha();
            GlStateManager.depthMask(true);
            GlStateManager.popMatrix();
            GlStateManager.disableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        }
    }
}
