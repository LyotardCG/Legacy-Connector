package legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.Render;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/**
 * The item frame renderer as legacy code names it ({@code RenderItemInFrameEvent.renderer}, the render manager's map); the modern renderer draws frames.
 * 1.7.10 kept this class and the wither skull's beside the tile entity renderers.
 */
public class RenderItemFrame extends Render {
    public static final RenderItemFrame INSTANCE = new RenderItemFrame();

    /** The frame's back, which mods draw their own frames with. */
    public IIcon field_94147_f;

    public RenderItemFrame() {
        updateIcons(new TextureMap(0, "textures/blocks"));
    }

    public void updateIcons(IIconRegister register) {
        this.field_94147_f = register.registerIcon("itemframe_background");
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof EntityItemFrame frame) doRender(frame, x, y, z, yaw, partialTicks);
    }

    public void doRender(EntityItemFrame frame, double x, double y, double z, float yaw, float partialTicks) {
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
