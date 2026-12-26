package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 1.14's immediate item draws ({@code ItemRenderer.renderStatic(stack, type)}, {@code renderWithMobState}): drawn at once, in the model-view space the mod
 * set up with the (emulated) GL matrix calls, with the light of the renderer that is running (full bright outside one) (forward/1.14.4/mc-calls.tsv). 1.15 draws into a buffer source.
 */
public final class Items1144 {
    private Items1144() {}

    public static void renderStatic(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context) {
        draw(renderer, null, stack, context, false);
    }

    public static void renderWithMobState(ItemRenderer renderer, ItemStack stack, LivingEntity entity, ItemDisplayContext context, boolean leftHand) {
        draw(renderer, entity, stack, context, leftHand);
    }

    private static void draw(ItemRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean leftHand) {
        if (stack == null || stack.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = new PoseStack();
        Render1144.immediate(buffers -> {
            if (entity != null) renderer.renderStatic(entity, stack, context, leftHand, pose, buffers, mc.level, Render1144.light(), OverlayTexture.NO_OVERLAY, entity.getId());
            else renderer.renderStatic(stack, context, Render1144.light(), OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        });
    }

    /** {@code BlockEntityRenderDispatcher.renderItem(blockEntity)}: 1.14's item form of a block entity (a TEISR drawing a chest), drawn at once. */
    public static void renderBlockEntityItem(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher dispatcher,
            net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        Render1144.immediate(buffers -> dispatcher.renderItem(blockEntity, new PoseStack(), buffers, Render1144.light(), OverlayTexture.NO_OVERLAY));
    }
}
