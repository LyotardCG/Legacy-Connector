package legacyconnector.vb1_7_3.net.minecraft.client.render.entity;

import legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.EntityModel;
import legacyconnector.vb1_7_3.net.minecraft.entity.LivingEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.passive.SquidEntity;
import legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11;

/** Beta squid renderer: the body turns about its middle by the squid's own tilt and roll, and the tentacles take their angle from it. */
public class SquidEntityRenderer extends LivingEntityRenderer {
    public SquidEntityRenderer(EntityModel model,float radius){super(model,radius);}
    protected void applyHandSwingRotation(SquidEntity entity,float age,float bodyYaw,float partial){
        float tilt=entity.lastTiltAngle+(entity.tiltAngle-entity.lastTiltAngle)*partial;
        float roll=entity.lastRollAngle+(entity.rollAngle-entity.lastRollAngle)*partial;
        GL11.glTranslatef(0,.5F,0);
        GL11.glRotatef(180-bodyYaw,0,1,0);
        GL11.glRotatef(tilt,1,0,0);
        GL11.glRotatef(roll,0,1,0);
        GL11.glTranslatef(0,-1.2F,0);
    }
    @Override protected void applyHandSwingRotation(LivingEntity entity,float age,float bodyYaw,float partial){
        if(entity instanceof SquidEntity squid)applyHandSwingRotation(squid,age,bodyYaw,partial);else super.applyHandSwingRotation(entity,age,bodyYaw,partial);
    }
    protected float getHeadBob(SquidEntity entity,float partial){return entity.lastTentacleAngle+(entity.tentacleAngle-entity.lastTentacleAngle)*partial;}
    @Override protected float getHeadBob(LivingEntity entity,float partial){return entity instanceof SquidEntity squid?getHeadBob(squid,partial):super.getHeadBob(entity,partial);}
}
