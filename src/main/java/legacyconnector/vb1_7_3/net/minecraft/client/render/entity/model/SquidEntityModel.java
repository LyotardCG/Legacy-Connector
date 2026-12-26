package legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model;

import legacyconnector.vb1_7_3.net.minecraft.client.model.ModelPart;

/** Beta squid geometry: a body and a ring of eight tentacles that swing together. */
public class SquidEntityModel extends EntityModel {
    private final ModelPart body=new ModelPart(0,0);
    private final ModelPart[] tentacles=new ModelPart[8];

    public SquidEntityModel(){
        body.addCuboid(-6,-8,-6,12,16,12);
        body.setPivot(0,8,0);
        for(int i=0;i<tentacles.length;i++){
            double around=i*Math.PI*2/tentacles.length;
            var tentacle=tentacles[i]=new ModelPart(48,0);
            tentacle.addCuboid(-1,0,-1,2,18,2);
            tentacle.setPivot((float)Math.cos(around)*5,15,(float)Math.sin(around)*5);
            tentacle.yaw=(float)(Math.PI/2-around);
        }
    }
    @Override public void setAngles(float limb,float amount,float age,float headYaw,float headPitch,float scale){
        for(var tentacle:tentacles)tentacle.pitch=age;
    }
    @Override public void render(float limb,float amount,float age,float headYaw,float headPitch,float scale){
        setAngles(limb,amount,age,headYaw,headPitch,scale);
        body.render(scale);
        for(var tentacle:tentacles)tentacle.render(scale);
    }
}
