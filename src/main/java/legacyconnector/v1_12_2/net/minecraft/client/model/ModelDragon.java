package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;

/**
 * 1.12.2 ender dragon. Neck and tail are one part drawn over and over along the way the dragon flew, and the left wing and legs are the right ones
 * mirrored.
 */
public class ModelDragon extends ModelBase {
    private static final float TURN = (float) Math.PI * 2F;
    private static final float DEGREE = (float) Math.PI / 180F;

    private final ModelRenderer head;
    private final ModelRenderer spine;
    private final ModelRenderer jaw;
    private final ModelRenderer body;
    private final ModelRenderer rearLeg;
    private final ModelRenderer frontLeg;
    private final ModelRenderer rearLegTip;
    private final ModelRenderer frontLegTip;
    private final ModelRenderer rearFoot;
    private final ModelRenderer frontFoot;
    private final ModelRenderer wing;
    private final ModelRenderer wingTip;
    private float partialTicks;

    public ModelDragon(float modelSize) {
        mcc$texture(this);
        head = mcc$head(this);
        jaw = head.childModels.get(0);
        spine = new ModelRenderer(this, "neck");
        spine.addBox("box", -5.0F, -5.0F, -5.0F, 10, 10, 10);
        spine.addBox("scale", -1.0F, -9.0F, -3.0F, 2, 4, 6);
        body = part(null, "body", 0.0F, 4.0F, 8.0F);
        body.addBox("body", -12.0F, 0.0F, -16.0F, 24, 24, 64);
        for (int z = -10; z <= 30; z += 20) body.addBox("scale", -1.0F, -6.0F, z, 2, 6, 12);
        wing = part(null, "wing", -12.0F, 5.0F, 2.0F);
        wing.addBox("bone", -56.0F, -4.0F, -4.0F, 56, 8, 8);
        wing.addBox("skin", -56.0F, 0.0F, 2.0F, 56, 0, 56);
        wingTip = part(wing, "wingtip", -56.0F, 0.0F, 0.0F);
        wingTip.addBox("bone", -56.0F, -2.0F, -2.0F, 56, 4, 4);
        wingTip.addBox("skin", -56.0F, 0.0F, 2.0F, 56, 0, 56);
        frontLeg = part(null, "frontleg", -12.0F, 20.0F, 2.0F);
        frontLeg.addBox("main", -4.0F, -4.0F, -4.0F, 8, 24, 8);
        frontLegTip = part(frontLeg, "frontlegtip", 0.0F, 20.0F, -1.0F);
        frontLegTip.addBox("main", -3.0F, -1.0F, -3.0F, 6, 24, 6);
        frontFoot = part(frontLegTip, "frontfoot", 0.0F, 23.0F, 0.0F);
        frontFoot.addBox("main", -4.0F, 0.0F, -12.0F, 8, 4, 16);
        rearLeg = part(null, "rearleg", -16.0F, 16.0F, 42.0F);
        rearLeg.addBox("main", -8.0F, -4.0F, -8.0F, 16, 32, 16);
        rearLegTip = part(rearLeg, "rearlegtip", 0.0F, 32.0F, -4.0F);
        rearLegTip.addBox("main", -6.0F, -2.0F, 0.0F, 12, 32, 12);
        rearFoot = part(rearLegTip, "rearfoot", 0.0F, 31.0F, 4.0F);
        rearFoot.addBox("main", -9.0F, 0.0F, -20.0F, 18, 6, 24);
    }

    /** The places of the parts on the dragon's 256x256 texture. */
    static void mcc$texture(ModelBase model) {
        model.textureWidth = 256;
        model.textureHeight = 256;
        model.setTextureOffset("body.body", 0, 0);
        model.setTextureOffset("body.scale", 220, 53);
        model.setTextureOffset("wing.bone", 112, 88);
        model.setTextureOffset("wing.skin", -56, 88);
        model.setTextureOffset("wingtip.bone", 112, 136);
        model.setTextureOffset("wingtip.skin", -56, 144);
        model.setTextureOffset("rearleg.main", 0, 0);
        model.setTextureOffset("rearlegtip.main", 196, 0);
        model.setTextureOffset("rearfoot.main", 112, 0);
        model.setTextureOffset("frontleg.main", 112, 104);
        model.setTextureOffset("frontlegtip.main", 226, 138);
        model.setTextureOffset("frontfoot.main", 144, 104);
        model.setTextureOffset("neck.box", 192, 104);
        model.setTextureOffset("neck.scale", 48, 0);
        model.setTextureOffset("head.upperhead", 112, 30);
        model.setTextureOffset("head.upperlip", 176, 44);
        model.setTextureOffset("head.scale", 0, 0);
        model.setTextureOffset("head.nostril", 112, 0);
        model.setTextureOffset("jaw.jaw", 176, 65);
    }

    /** The head with the jaw as its child. */
    static ModelRenderer mcc$head(ModelBase model) {
        ModelRenderer head = new ModelRenderer(model, "head");
        head.addBox("upperlip", -6.0F, -1.0F, -24.0F, 12, 5, 16);
        head.addBox("upperhead", -8.0F, -8.0F, -10.0F, 16, 16, 16);
        head.mirror = true;
        head.addBox("scale", -5.0F, -12.0F, -4.0F, 2, 4, 6);
        head.addBox("nostril", -5.0F, -3.0F, -22.0F, 2, 2, 4);
        head.mirror = false;
        head.addBox("scale", 3.0F, -12.0F, -4.0F, 2, 4, 6);
        head.addBox("nostril", 3.0F, -3.0F, -22.0F, 2, 2, 4);
        ModelRenderer jaw = new ModelRenderer(model, "jaw");
        jaw.setRotationPoint(0.0F, 4.0F, -8.0F);
        jaw.addBox("jaw", -6.0F, 0.0F, -16.0F, 12, 4, 16);
        head.addChild(jaw);
        return head;
    }

    private ModelRenderer part(ModelRenderer parent, String name, float x, float y, float z) {
        ModelRenderer part = new ModelRenderer(this, name);
        part.setRotationPoint(x, y, z);
        if (parent != null) parent.addChild(part);
        return part;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTickTime) {
        partialTicks = partialTickTime;
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        EntityDragon dragon = (EntityDragon) entityIn;
        GlStateManager.pushMatrix();
        float before = EntityDragon.mcc$get$prevAnimTime(dragon);
        float flap = (before + (EntityDragon.mcc$get$animTime(dragon) - before) * partialTicks) * TURN;
        jaw.rotateAngleX = (float) (Math.sin(flap) + 1.0D) * 0.2F;
        float lift = (float) (Math.sin(flap - 1.0F) + 1.0D);
        lift = (lift * lift + lift * 2.0F) * 0.05F;
        GlStateManager.translate(0.0F, lift - 2.0F, -3.0F);
        GlStateManager.rotate(lift * 2.0F, 1.0F, 0.0F, 0.0F);

        double[] neckEnd = dragon.getMovementOffsets(6, partialTicks);
        double yaw = dragon.getMovementOffsets(5, partialTicks)[0];
        float bank = wrap(yaw - dragon.getMovementOffsets(10, partialTicks)[0]);
        float heading = wrap(yaw + bank / 2.0F);
        float[] at = {0.0F, 20.0F, -12.0F};
        for (int i = 0; i < 5; i++) {
            double[] place = dragon.getMovementOffsets(5 - i, partialTicks);
            float wave = (float) Math.cos(i * 0.45F + flap) * 0.15F;
            spine.rotateAngleY = wrap(place[0] - neckEnd[0]) * DEGREE * 1.5F;
            spine.rotateAngleX = wave + dragon.getHeadPartYOffset(i, neckEnd, place) * DEGREE * 1.5F * 5.0F;
            spine.rotateAngleZ = -wrap(place[0] - heading) * DEGREE * 1.5F;
            segment(at, scale);
        }
        head.setRotationPoint(at[0], at[1], at[2]);
        double[] nose = dragon.getMovementOffsets(0, partialTicks);
        head.rotateAngleY = wrap(nose[0] - neckEnd[0]) * DEGREE;
        head.rotateAngleX = wrap(dragon.getHeadPartYOffset(6, neckEnd, nose)) * DEGREE * 1.5F * 5.0F;
        head.rotateAngleZ = -wrap(nose[0] - heading) * DEGREE;
        head.render(scale);

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-bank * 1.5F, 0.0F, 0.0F, 1.0F);
        GlStateManager.translate(0.0F, -1.0F, 0.0F);
        body.rotateAngleZ = 0.0F;
        body.render(scale);
        wing.rotateAngleX = 0.125F - (float) Math.cos(flap) * 0.2F;
        wing.rotateAngleY = 0.25F;
        wing.rotateAngleZ = (float) (Math.sin(flap) + 0.125D) * 0.8F;
        wingTip.rotateAngleZ = -((float) (Math.sin(flap + 2.0F) + 0.5D)) * 0.75F;
        rearLeg.rotateAngleX = 1.0F + lift * 0.1F;
        rearLegTip.rotateAngleX = 0.5F + lift * 0.1F;
        rearFoot.rotateAngleX = 0.75F + lift * 0.1F;
        frontLeg.rotateAngleX = 1.3F + lift * 0.1F;
        frontLegTip.rotateAngleX = -0.5F - lift * 0.1F;
        frontFoot.rotateAngleX = 0.75F + lift * 0.1F;
        for (int side = 0; side < 2; side++) {
            GlStateManager.enableCull();
            wing.render(scale);
            frontLeg.render(scale);
            rearLeg.render(scale);
            GlStateManager.scale(-1.0F, 1.0F, 1.0F);
            // mirrored, the outer faces turn the other way round
            if (side == 0) GlStateManager.cullFace(GlStateManager.CullFace.FRONT);
        }
        GlStateManager.popMatrix();
        GlStateManager.cullFace(GlStateManager.CullFace.BACK);
        GlStateManager.disableCull();

        float bend = 0.0F;
        at[0] = 0.0F;
        at[1] = 10.0F;
        at[2] = 60.0F;
        double[] tailRoot = dragon.getMovementOffsets(11, partialTicks);
        for (int i = 0; i < 12; i++) {
            double[] place = dragon.getMovementOffsets(12 + i, partialTicks);
            bend = (float) (bend + Math.sin(i * 0.45F + flap) * 0.05F);
            spine.rotateAngleY = (wrap(place[0] - tailRoot[0]) * 1.5F + 180.0F) * DEGREE;
            spine.rotateAngleX = bend + (float) (place[1] - tailRoot[1]) * DEGREE * 1.5F * 5.0F;
            spine.rotateAngleZ = wrap(place[0] - heading) * DEGREE * 1.5F;
            segment(at, scale);
        }
        GlStateManager.popMatrix();
    }

    /** Draws the neck part at a place and moves the place to its end. */
    private void segment(float[] at, float scale) {
        spine.setRotationPoint(at[0], at[1], at[2]);
        double level = Math.cos(spine.rotateAngleX) * 10.0D;
        at[1] = (float) (at[1] + Math.sin(spine.rotateAngleX) * 10.0D);
        at[2] = (float) (at[2] - Math.cos(spine.rotateAngleY) * level);
        at[0] = (float) (at[0] - Math.sin(spine.rotateAngleY) * level);
        spine.render(scale);
    }

    /** Degrees in [-180, 180). */
    private static float wrap(double degrees) {
        while (degrees >= 180.0D) degrees -= 360.0D;
        while (degrees < -180.0D) degrees += 360.0D;
        return (float) degrees;
    }
}
