package legacyconnector.vb1_7_3.net.minecraft.client.render.entity;

import legacyconnector.vb1_7_3.net.minecraft.entity.LivingEntity;
import legacyconnector.vb1_7_3.net.minecraft.client.render.item.HeldItemRenderer;

/** Per-dispatch camera information consumed by original nameplate renderers. */
public class EntityRenderDispatcher {
    public static final EntityRenderDispatcher INSTANCE = new EntityRenderDispatcher();
    public LivingEntity cameraEntity;
    public legacyconnector.vb1_7_3.net.minecraft.client.option.GameOptions options=legacyconnector.vb1_7_3.net.minecraft.client.Minecraft.mcc$instance().options;
    /** The world of the entity being drawn; renderers read it for light (original RenderManager.worldObj). */
    public legacyconnector.vb1_7_3.net.minecraft.world.World world;
    public float yaw,pitch;
    public HeldItemRenderer heldItemRenderer=new HeldItemRenderer();
    public legacyconnector.vb1_7_3.net.minecraft.client.texture.TextureManager textureManager=legacyconnector.vb1_7_3.net.minecraft.client.texture.TextureManager.mcc$instance();
    /**
     * Beta's {@code getEntityRenderObject}: the renderer registered for the entity's class or its nearest superclass; for the base game's
     * own animals the Beta renderer the layer has. Null when there is none (Beta always had one, the player's shadow-only base renderer).
     */
    public EntityRenderer get(legacyconnector.vb1_7_3.net.minecraft.entity.Entity entity){
        if(entity==null)return null;
        EntityRenderer renderer=org.kylebeep.legacyconnector.vb1_7_3.RenderersB173.rendererOf(entity.getClass());
        if(renderer!=null&&renderer.dispatcher!=this){
            // the caller draws with it at once: it looks at the scene through the same camera
            var own=renderer.dispatcher;own.cameraEntity=cameraEntity;own.yaw=yaw;own.pitch=pitch;own.world=world;
        }
        return renderer;
    }
    public void render(legacyconnector.vb1_7_3.net.minecraft.entity.Entity entity,double x,double y,double z,float yaw,float partial) {
        // inside another original renderer (a tile entity renderer that draws an entity: TF2 Teleporter's base and propeller), the entity's own
        // captured renderer draws into the same geometry, relative to the current matrix
        if(entity!=null&&org.kylebeep.legacyconnector.vb1_7_3.RendererContextB173.active()){
            var info=org.kylebeep.legacyconnector.vb1_7_3.RenderersB173.info(entity.getClass());
            if(info!=null){synchronized(info.renderer()){info.renderer().render(entity,x,y,z,yaw,partial);}return;}
        }
        org.kylebeep.legacyconnector.vb1_7_3.GuiDrawB173.entity(entity,x,y,z,yaw,partial);
    }
}
