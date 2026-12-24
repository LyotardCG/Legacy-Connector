package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.DeltaTracker;

/**
 * Client helpers of {@code mixin-targets.tsv} ({@code rewrap} flags of client targets): kept out of {@link MixinTargetCompat}, which dedicated servers
 * load, because a helper that makes a client type would fail that class there.
 */
public final class MixinTargetClientCompat {
    private MixinTargetClientCompat() {}

    /**
     * The tracker carrying a partial tick a mixin replaced ({@code rewrap} rows): 1.16-1.20 passed the frame's partial tick as one {@code float} that
     * every later use got, 1.21.1 passes the tracker on. The tracker itself while the value is unchanged; otherwise one whose partial tick is the
     * replaced value (either kind, as the old parameter was the only one) and whose tick deltas are the frame's (old screens got the delta, not the
     * partial tick).
     */
    public static DeltaTracker withPartialTick(DeltaTracker tracker, float partialTick) {
        if (Float.floatToIntBits(partialTick) == Float.floatToIntBits(MixinTargetCompat.partialTick(tracker))) return tracker;
        return new DeltaTracker() {
            @Override
            public float getGameTimeDeltaTicks() {
                return tracker.getGameTimeDeltaTicks();
            }

            @Override
            public float getGameTimeDeltaPartialTick(boolean runsNormally) {
                return partialTick;
            }

            @Override
            public float getRealtimeDeltaTicks() {
                return tracker.getRealtimeDeltaTicks();
            }
        };
    }

    /**
     * 1.16-1.20 {@code LevelRenderer.renderLevel} took the camera's rotation as a {@code PoseStack} (built by {@code GameRenderer.renderLevel}); 1.21.1
     * passes it as a matrix ({@code frustumMatrix}), which every use of the old stack (model view, culling, section layers) takes now. A stack holding
     * that matrix is read; a replaced stack's pose goes back into the matrix ({@code rewrap}).
     */
    public static com.mojang.blaze3d.vertex.PoseStack cameraPose(org.joml.Matrix4f frustumMatrix) {
        com.mojang.blaze3d.vertex.PoseStack stack = new com.mojang.blaze3d.vertex.PoseStack();
        stack.mulPose(new org.joml.Matrix4f(frustumMatrix));
        return stack;
    }

    public static org.joml.Matrix4f withCameraPose(org.joml.Matrix4f frustumMatrix, com.mojang.blaze3d.vertex.PoseStack replaced) {
        if (replaced == null) return frustumMatrix;
        org.joml.Matrix4f pose = replaced.last().pose();
        return pose.equals(frustumMatrix) ? frustumMatrix : new org.joml.Matrix4f(pose);
    }

    /** 1.20.1 {@code ClientLevel.addPlayer(id, player)} is 1.21.1's {@code addEntity(entity)} for a player: its handlers run for players only. */
    public static boolean isClientPlayer(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.client.player.AbstractClientPlayer;
    }

    public static net.minecraft.client.player.AbstractClientPlayer clientPlayerOf(net.minecraft.world.entity.Entity entity) {
        return (net.minecraft.client.player.AbstractClientPlayer) entity;
    }

    /**
     * {@code this=} helper of the C rows that moved 1.19.2 {@code ItemRenderer}'s GUI item methods to {@code GuiGraphics}: a handler that took the mixin
     * for the item renderer gets the game's, and the graphics object becomes the one its 1.19.2 item calls draw with ({@code Gui1192.pose}).
     */
    /**
     * {@code this=} helper of the C row that moved Forge 1.19.2 {@code Screen.renderTooltipInternal} to {@code GuiGraphics}: a handler that took the mixin
     * for the screen gets the screen being drawn (1.19.2 drew a screen's tooltip from its own render; null outside a screen, as no screen drew then).
     */
    public static net.minecraft.client.gui.screens.Screen screenOf(Object graphics) {
        return net.minecraft.client.Minecraft.getInstance().screen;
    }

    public static net.minecraft.client.renderer.entity.ItemRenderer itemRendererOf(Object graphics) {
        if (graphics instanceof net.minecraft.client.gui.GuiGraphics g) org.kylepitcock.legacyconnector.v1_19_2.migrate.Gui1192.pose(g);
        return net.minecraft.client.Minecraft.getInstance().getItemRenderer();
    }

    /**
     * 1.19.2 {@code ItemRenderer.renderGuiItem(stack, x, y, model)} took the item's model; 1.21.1 {@code GuiGraphics.renderItem} looks it up itself from
     * its entity, level and seed. The handler gets the model for the client player and level, which differs only for items whose model overrides read
     * the holder.
     */
    public static net.minecraft.client.resources.model.BakedModel guiModelOf(net.minecraft.world.item.ItemStack stack) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
    }

    /**
     * The {@code PoseStack} parameter of a 1.19.2 screen method that 1.20 moved to {@code GuiGraphics} (argmap token {@code @this}): the graphics
     * object's stack, which also becomes the one the handler's 1.19.2 drawing calls draw with ({@code Gui1192.pose}).
     */
    public static com.mojang.blaze3d.vertex.PoseStack graphicsPose(Object graphics) {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.Gui1192.pose((net.minecraft.client.gui.GuiGraphics) graphics);
    }

    /**
     * {@code this=} helper of the C row that moved 1.16 {@code ClientWorld.onEntityRemoved} to {@code ClientLevel$EntityCallbacks.onTrackingEnd}: a handler
     * that took the mixin for the level gets the client level (the callbacks only run for the level the client plays in).
     */
    public static net.minecraft.client.multiplayer.ClientLevel clientLevelOf(Object callbacks) {
        return net.minecraft.client.Minecraft.getInstance().level;
    }

    /**
     * 1.16-1.19.2 {@code BlockModel.bake} took the bakery; 1.21.1's takes a baker. The game's bakers are the bakery's own ({@code ModelBakerImpl}); for
     * another one the bakery of the last model load.
     */
    public static net.minecraft.client.resources.model.ModelBakery bakeryOf(net.minecraft.client.resources.model.ModelBaker baker) {
        if (baker instanceof org.kylepitcock.legacyconnector.mixin.ModelBakerImplAccessor a) return a.legacyconnector$getBakery();
        return legacyconnector.v1_20_1.net.minecraftforge.client.model.ForgeModelBakery.instance().bakery();
    }

    /** 1.16-1.20.1 {@code BlockModel.bake}'s model location (1.20.2 dropped it): the model's own name, null when it is none. */
    public static net.minecraft.resources.ResourceLocation modelNameOf(net.minecraft.client.renderer.block.model.BlockModel model) {
        return model == null || model.name == null ? null : net.minecraft.resources.ResourceLocation.tryParse(model.name);
    }
}
