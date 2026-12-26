package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import legacyconnector.v1_12_2.net.minecraft.client.entity.AbstractClientPlayer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;

/** The two round ears of the player deadmau5, on the head and turning with it. */
public class LayerDeadmau5Head implements LayerRenderer<AbstractClientPlayer> {
    private final RenderPlayer playerRenderer;

    public LayerDeadmau5Head(RenderPlayer playerRendererIn) {
        this.playerRenderer = playerRendererIn;
    }

    @Override
    public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        if (!"deadmau5".equals(player.getName()) || !player.hasSkin() || player.isInvisible()) return;
        playerRenderer.bindTexture(player.getLocationSkin());
        float prevYaw = Entity.mcc$get$prevRotationYaw(player), prevPitch = Entity.mcc$get$prevRotationPitch(player);
        float prevBody = EntityLivingBase.mcc$get$prevRenderYawOffset(player);
        float yaw = prevYaw + (Entity.mcc$get$rotationYaw(player) - prevYaw) * partialTicks
                - (prevBody + (EntityLivingBase.mcc$get$renderYawOffset(player) - prevBody) * partialTicks);
        float pitch = prevPitch + (Entity.mcc$get$rotationPitch(player) - prevPitch) * partialTicks;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(yaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(0.375F * side, 0.0F, 0.0F);
            GlStateManager.translate(0.0F, -0.375F, 0.0F);
            GlStateManager.rotate(-pitch, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(-yaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.scale(1.3333334F, 1.3333334F, 1.3333334F);
            playerRenderer.getMainModel().renderDeadmau5Head(0.0625F);
            GlStateManager.popMatrix();
        }
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}
