package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelIronGolem;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityIronGolem;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's iron golem renderer (also the base of mod golems): the golem model and texture, the sway of its walk and the poppy it holds out. Mod
 * subclasses override the typed methods or call them through {@code super}.
 */
public class RenderIronGolem extends RenderLiving {
    private static final ResourceLocation ironGolemTextures = new ResourceLocation("textures/entity/iron_golem/iron_golem.png");
    /** The layer's earlier name of the field above. */
    private static final ResourceLocation TEXTURE = ironGolemTextures;
    private final ModelIronGolem ironGolemModel;

    public RenderIronGolem() {
        super(new ModelIronGolem(), 0.5F);
        this.ironGolemModel = (ModelIronGolem) mainModel;
    }

    protected ResourceLocation getEntityTexture(EntityIronGolem golem) {
        return ironGolemTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof EntityIronGolem golem ? getEntityTexture(golem) : ironGolemTextures;
    }

    protected void rotateCorpse(EntityIronGolem golem, float age, float bodyYaw, float partialTicks) {
        super.rotateCorpse(golem, age, bodyYaw, partialTicks);
        float amount = EntityLivingBase.mcc$get$limbSwingAmount(golem);
        if (amount < 0.01D) return;
        GL11.glRotatef(mcc$sway(EntityLivingBase.mcc$get$limbSwing(golem), amount, partialTicks), 0.0F, 0.0F, 1.0F);
    }

    /** The lean to the side, in degrees: from -6.5 to 6.5 and back over 13 units of the walk. */
    static float mcc$sway(float limbSwing, float amount, float partialTicks) {
        float step = limbSwing - amount * (1.0F - partialTicks) + 6.0F;
        return 6.5F * ((Math.abs(step % 13.0F - 6.5F) - 3.25F) / 3.25F);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase entity, float age, float bodyYaw, float partialTicks) {
        if (entity instanceof EntityIronGolem golem) rotateCorpse(golem, age, bodyYaw, partialTicks);
        else super.rotateCorpse(entity, age, bodyYaw, partialTicks);
    }

    protected void renderEquippedItems(EntityIronGolem golem, float partialTicks) {
        super.renderEquippedItems(golem, partialTicks);
        if (golem.getHoldRoseTick() == 0) return;
        GL11.glEnable(0x803A); // GL_RESCALE_NORMAL
        GL11.glPushMatrix();
        GL11.glRotatef(5.0F + 180.0F * ironGolemModel.ironGolemRightArm.rotateAngleX / (float) Math.PI, 1.0F, 0.0F, 0.0F);
        GL11.glTranslatef(-0.6875F, 1.25F, -0.9375F);
        GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(0.8F, -0.8F, 0.8F);
        int light = golem.getBrightnessForRender(partialTicks);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        bindTexture(TextureMap.locationBlocksTexture);
        field_147909_c.renderBlockAsItem(Blocks.red_flower, 0, 1.0F);
        GL11.glPopMatrix();
        GL11.glDisable(0x803A);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partialTicks) {
        if (entity instanceof EntityIronGolem golem) renderEquippedItems(golem, partialTicks);
        else super.renderEquippedItems(entity, partialTicks);
    }
}
