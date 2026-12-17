package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 1.16's {@code TileEntityRenderer} (Mojang: {@code BlockEntityRenderer}), an abstract class built with the dispatcher; 1.17 made
 * {@code BlockEntityRenderer} an interface built from a {@code BlockEntityRendererProvider.Context}. The loader renames the 1.16 class to this one
 * ({@code forward/1.16.5/mc-classes.tsv}), so a legacy renderer keeps its super class, its constructor and the {@code renderer} field, and is a 1.17+
 * renderer through the interface.
 */
public abstract class BlockEntityRenderer1165<T extends BlockEntity> implements BlockEntityRenderer<T> {
    protected final BlockEntityRenderDispatcher renderer;

    public BlockEntityRenderer1165(BlockEntityRenderDispatcher renderer) {
        this.renderer = renderer;
    }

    /** 1.16 name of {@link #shouldRenderOffScreen}: a legacy override is asked. */
    public boolean isGlobalRenderer(T blockEntity) {
        return false;
    }

    @Override
    public boolean shouldRenderOffScreen(T blockEntity) {
        return isGlobalRenderer(blockEntity);
    }
}
