package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelDragon;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderHelper;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;

/**
 * 1.12.2 dragon renderer. Mods use its crystal beam (texture and {@link #renderCrystalBeams}) for the beams of their own bosses. The dragon
 * itself is drawn by the modern renderer; a mod's own dragon is drawn with the legacy model, without its glowing eyes and death beams (1.12's two layers
 * are not there).
 */
public class RenderDragon extends RenderLiving<EntityDragon> {
    public static final ResourceLocation ENDERCRYSTAL_BEAM_TEXTURES = new ResourceLocation("textures/entity/endercrystal/endercrystal_beam.png");
    private static final ResourceLocation DRAGON_EXPLODING_TEXTURES = new ResourceLocation("textures/entity/enderdragon/dragon_exploding.png");
    private static final ResourceLocation DRAGON_TEXTURES = new ResourceLocation("textures/entity/enderdragon/dragon.png");

    public RenderDragon(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelDragon(0.0F), 0.5F);
    }

    @Override
    public void doRender(EntityDragon entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (entity.mcc$entity != null && !(entity.mcc$entity instanceof org.kylebeep.legacyconnector.v1_12_2.entity.Host1122)) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected void applyRotations(EntityDragon entityLiving, float ageInTicks, float rotationYaw, float partialTicks) {
        float yaw = (float) entityLiving.getMovementOffsets(7, partialTicks)[0];
        float climb = (float) (entityLiving.getMovementOffsets(5, partialTicks)[1] - entityLiving.getMovementOffsets(10, partialTicks)[1]);
        GlStateManager.rotate(-yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(climb * 10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(0.0F, 0.0F, 1.0F);
        int dead = EntityDragon.mcc$get$deathTime(entityLiving);
        if (dead > 0) {
            float fallen = Math.min(1.0F, MathHelper.sqrt((dead + partialTicks - 1.0F) / 20.0F * 1.6F));
            GlStateManager.rotate(fallen * getDeathMaxRotation(entityLiving), 0.0F, 0.0F, 1.0F);
        }
    }

    /** A dying dragon is eaten away along its second texture's alpha; a hurt one gets a red coat. */
    @Override
    protected void renderModel(EntityDragon dragon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor) {
        int dying = EntityDragon.mcc$get$deathTicks(dragon);
        if (dying > 0) {
            GlStateManager.depthFunc(515);
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(516, dying / 200.0F);
            bindTexture(DRAGON_EXPLODING_TEXTURES);
            mainModel.render(dragon, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor);
            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.depthFunc(514);
        }
        bindEntityTexture(dragon);
        mainModel.render(dragon, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor);
        if (EntityDragon.mcc$get$hurtTime(dragon) > 0) {
            GlStateManager.depthFunc(514);
            GlStateManager.disableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(770, 771);
            GlStateManager.color(1.0F, 0.0F, 0.0F, 0.5F);
            mainModel.render(dragon, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor);
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
        }
        GlStateManager.depthFunc(515); // 1.12.2 left it at "equal" after a dying dragon that was not hurt
    }

    /** The beam from a crystal to what it heals: an eight-sided tube of the bound texture, moving with the ticks. */
    public static void renderCrystalBeams(double x, double y, double z, float partialTicks, double fromX, double fromY, double fromZ, int ticks,
            double toX, double toY, double toZ) {
        float dx = (float) (toX - fromX);
        float dy = (float) (toY - 1.0D - fromY);
        float dz = (float) (toZ - fromZ);
        float flat = (float) Math.sqrt(dx * dx + dz * dz);
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 2.0F, (float) z);
        GlStateManager.rotate((float) -Math.atan2(dz, dx) * (180F / (float) Math.PI) - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate((float) -Math.atan2(flat, dy) * (180F / (float) Math.PI) - 90.0F, 1.0F, 0.0F, 0.0F);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableCull();
        GlStateManager.shadeModel(7425);
        float start = 0.0F - ((float) ticks + partialTicks) * 0.01F;
        float end = length / 32.0F - ((float) ticks + partialTicks) * 0.01F;
        buffer.begin(5, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int j = 0; j <= 8; ++j) {
            float angle = (float) (j % 8) * ((float) Math.PI * 2F) / 8.0F;
            float sin = (float) Math.sin(angle) * 0.75F;
            float cos = (float) Math.cos(angle) * 0.75F;
            float u = (float) (j % 8) / 8.0F;
            buffer.pos(sin * 0.2F, cos * 0.2F, 0.0D).tex(u, start).color(0, 0, 0, 255).endVertex();
            buffer.pos(sin, cos, length).tex(u, end).color(255, 255, 255, 255).endVertex();
        }
        tessellator.draw();
        GlStateManager.enableCull();
        GlStateManager.shadeModel(7424);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    @Override
    public ResourceLocation getEntityTexture(EntityDragon entity) {
        return DRAGON_TEXTURES;
    }
}
