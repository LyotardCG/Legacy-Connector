package legacyconnector.v1_12_2.net.minecraft.client.particle;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 footprint: a quarter block of texture flat on the ground for ten seconds, faint and fading in the second half. */
public class ParticleFootStep extends Particle {
    private static final ResourceLocation FOOTPRINT_TEXTURE = new ResourceLocation("textures/particle/footprint.png");
    private int footstepAge;
    private final int footstepMaxAge;
    private final TextureManager currentFootSteps;

    protected ParticleFootStep(TextureManager currentFootStepsIn, World worldIn, double xCoordIn, double yCoordIn, double zCoordIn) {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, 0.0D, 0.0D, 0.0D);
        currentFootSteps = currentFootStepsIn;
        motionX = 0.0D;
        motionY = 0.0D;
        motionZ = 0.0D;
        footstepMaxAge = 200;
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity entityIn, float partialTicks, float rotationX, float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
        float age = (footstepAge + partialTicks) / footstepMaxAge;
        float alpha = Math.min(2.0F - age * age * 2.0F, 1.0F) * 0.2F;
        double x = (float) (posX - interpPosX), y = (float) (posY - interpPosY), z = (float) (posZ - interpPosZ);
        float light = world.getLightBrightness(new BlockPos(posX, posY, posZ));
        GlStateManager.disableLighting();
        currentFootSteps.bindTexture(FOOTPRINT_TEXTURE);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.pos(x - 0.125D, y, z + 0.125D).tex(0.0D, 1.0D).color(light, light, light, alpha).endVertex();
        buffer.pos(x + 0.125D, y, z + 0.125D).tex(1.0D, 1.0D).color(light, light, light, alpha).endVertex();
        buffer.pos(x + 0.125D, y, z - 0.125D).tex(1.0D, 0.0D).color(light, light, light, alpha).endVertex();
        buffer.pos(x - 0.125D, y, z - 0.125D).tex(0.0D, 0.0D).color(light, light, light, alpha).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
    }

    @Override
    public void onUpdate() {
        if (++footstepAge == footstepMaxAge) setExpired();
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    public static class Factory implements IParticleFactory {
        @Override
        public Particle createParticle(int particleID, World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeedIn, double ySpeedIn, double zSpeedIn,
                int... p_178902_15_) {
            return new ParticleFootStep(Minecraft.getMinecraft().getTextureManager(), worldIn, xCoordIn, yCoordIn, zCoordIn);
        }
    }
}
