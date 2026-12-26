package legacyconnector.vb1_7_3.net.minecraft.client.render.block.entity;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.BlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.SignBlockEntity;
import legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11;

/** Beta 1.7.3 {@code TileEntitySignRenderer}, for the signs a mod draws itself ({@link BlockEntityRenderDispatcher#render}). */
public class SignBlockEntityRenderer extends BlockEntityRenderer {
    private static final float SIZE = 0.6666667F;
    private final SignModel model = new SignModel();

    /** The board's turn in degrees: sixteenths for a standing sign, the side it hangs on for a wall sign. */
    static float turn(boolean standing, int meta) {
        if (standing) return meta * 360 / 16.0F;
        return switch (meta) {
            case 2 -> 180;
            case 4 -> 90;
            case 5 -> -90;
            default -> 0;
        };
    }

    @Override public void render(BlockEntity tile, double x, double y, double z, float partialTicks) {
        if (!(tile instanceof SignBlockEntity sign)) return;
        int blockId = sign.world == null ? 0 : sign.world.getBlockId(sign.x, sign.y, sign.z);
        // the standing sign's block (id 63); everything else hangs on a wall, as in Beta
        boolean standing = blockId == 63;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef((float) x + 0.5F, (float) y + 0.75F * SIZE, (float) z + 0.5F);
            GL11.glRotatef(-turn(standing, sign.getPushedBlockData()), 0, 1, 0);
            if (!standing) GL11.glTranslatef(0, -0.3125F, -0.4375F);
            model.stick.visible = standing;
            bindTexture("/item/sign.png");
            GL11.glPushMatrix();
            GL11.glScalef(SIZE, -SIZE, -SIZE);
            model.render();
            GL11.glPopMatrix();
            var font = dispatcher.getTextRenderer();
            float scale = 0.016666668F * SIZE;
            GL11.glTranslatef(0, 0.5F * SIZE, 0.07F * SIZE);
            GL11.glScalef(scale, -scale, scale);
            GL11.glNormal3f(0, 0, -scale);
            GL11.glDepthMask(false);
            // Beta also framed the line being edited; the native sign screen shows that itself
            for (int line = 0; line < sign.texts.length; line++) {
                String text = sign.texts[line] == null ? "" : sign.texts[line];
                font.draw(text, -font.getWidth(text) / 2, line * 10 - sign.texts.length * 5, 0);
            }
            GL11.glDepthMask(true);
            GL11.glColor4f(1, 1, 1, 1);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
