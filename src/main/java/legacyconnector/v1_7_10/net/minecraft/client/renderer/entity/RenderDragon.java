package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** 1.7.10's ender dragon renderer (also the base of mod dragons): the dragon model and texture. */
public class RenderDragon extends RenderLiving {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/enderdragon/dragon.png");

    public RenderDragon() {
        super(new legacyconnector.v1_7_10.net.minecraft.client.model.ModelDragon(0.0F), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    /**
     * Phantom: 1.2.5's static {@code RenderDragon.dragon}, the dragon drawn last, whose health the HUD showed as the boss bar before it set the field to null; see
     * {@link #mcc$get$mcc125$dragon}.
     */
    @Deprecated
    private static legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragon mcc125$dragon;

    /** The dragon of the client world (the game draws its bar from the server's boss event and clears nothing), null when there is none. */
    public static legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragon mcc$get$mcc125$dragon() {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.DEDICATED_SERVER) return null;
        return Client.dragon();
    }

    /** A mod's renderer put its own dragon here to get the boss bar: the bar every mod boss has since 1.4 shows it. Null (the bar was drawn) changes nothing. */
    public static void mcc$set$mcc125$dragon(legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragon dragon) {
        if (dragon == null || dragon.mcc$entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) return; // the game's own has its bar
        legacyconnector.v1_7_10.net.minecraft.entity.boss.BossStatus.setBossStatus(dragon, false);
    }

    private static final class Client {
        static legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragon dragon() {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null || mc.level == null) return null;
            for (var e : mc.level.entitiesForRendering()) {
                if (!e.isRemoved() && org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(e)
                        instanceof legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragon dragon) return dragon;
            }
            return null;
        }
    }
}
