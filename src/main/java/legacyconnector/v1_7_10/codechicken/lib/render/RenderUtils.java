package legacyconnector.v1_7_10.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** CodeChickenLib's drawing helpers: outlines in the world and fluids. */
public class RenderUtils {
    /** Moves the origin from the viewer to the world's, for drawing with world coordinates. */
    public static void translateToWorldCoords(Entity viewer, float partialTicks) {
        double x = Entity.mcc$get$lastTickPosX(viewer);
        double y = Entity.mcc$get$lastTickPosY(viewer);
        double z = Entity.mcc$get$lastTickPosZ(viewer);
        GL11.glTranslated(-(x + (Entity.mcc$get$posX(viewer) - x) * partialTicks), -(y + (Entity.mcc$get$posY(viewer) - y) * partialTicks),
                -(z + (Entity.mcc$get$posZ(viewer) - z) * partialTicks));
    }

    /** The twelve edges of the box as lines. */
    public static void drawCuboidOutline(Cuboid6 c) {
        Tessellator t = Tessellator.mcc$get$instance();
        for (Vector3 level : new Vector3[] {c.min, c.max}) {
            t.startDrawing(GL11.GL_LINE_STRIP);
            for (int corner = 0; corner <= 4; corner++) corner(t, c, corner, level.y);
            t.draw();
        }
        t.startDrawing(GL11.GL_LINES);
        for (int corner = 0; corner < 4; corner++) {
            corner(t, c, corner, c.min.y);
            corner(t, c, corner, c.max.y);
        }
        t.draw();
    }

    private static void corner(Tessellator t, Cuboid6 c, int corner, double y) {
        int i = corner & 3;
        t.addVertex(i == 1 || i == 2 ? c.max.x : c.min.x, y, i >= 2 ? c.max.z : c.min.z);
    }

    /** A four-sided face covered with the icon, repeated every {@code res} along both edges (points counterclockwise from its first corner). */
    public static void renderFluidQuad(Vector3 point1, Vector3 point2, Vector3 point3, Vector3 point4, IIcon icon, double res) {
        renderFluidQuad(point2, point4.copy().subtract(point1), point1.copy().subtract(point2), icon, res);
    }

    /** A parallelogram from {@code base} covered with the icon, repeated every {@code res} along both edges. */
    public static void renderFluidQuad(Vector3 base, Vector3 wide, Vector3 high, IIcon icon, double res) {
        Tessellator t = Tessellator.mcc$get$instance();
        double u = icon.getMinU();
        double du = icon.getMaxU() - u;
        double v = icon.getMaxV();
        double dv = v - icon.getMinV();
        double w = wide.mag();
        double h = high.mag();
        for (double x1 = 0; x1 < w; x1 += res) {
            double x2 = Math.min(w, x1 + res);
            double u2 = u + (x2 - x1) / res * du;
            for (double y1 = 0; y1 < h; y1 += res) {
                double y2 = Math.min(h, y1 + res);
                double v2 = v - (y2 - y1) / res * dv;
                vertex(t, base, wide, x1 / w, high, y2 / h, u, v2);
                vertex(t, base, wide, x1 / w, high, y1 / h, u, v);
                vertex(t, base, wide, x2 / w, high, y1 / h, u2, v);
                vertex(t, base, wide, x2 / w, high, y2 / h, u2, v2);
            }
        }
    }

    private static void vertex(Tessellator t, Vector3 base, Vector3 wide, double x, Vector3 high, double y, double u, double v) {
        t.addVertexWithUV(base.x + wide.x * x + high.x * y, base.y + wide.y * x + high.y * y, base.z + wide.z * x + high.z * y, u, v);
    }

    /** All six faces of the box covered with the icon, into the started Tessellator. */
    public static void renderFluidCuboid(Cuboid6 c, IIcon icon, double res) {
        double x1 = c.min.x, y1 = c.min.y, z1 = c.min.z, x2 = c.max.x, y2 = c.max.y, z2 = c.max.z;
        fluidFace(icon, res, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        fluidFace(icon, res, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);
        fluidFace(icon, res, x1, y2, z1, x1, y1, z1, x1, y1, z2, x1, y2, z2);
        fluidFace(icon, res, x2, y2, z2, x2, y1, z2, x2, y1, z1, x2, y2, z1);
        fluidFace(icon, res, x2, y2, z1, x2, y1, z1, x1, y1, z1, x1, y2, z1);
        fluidFace(icon, res, x1, y2, z2, x1, y1, z2, x2, y1, z2, x2, y2, z2);
    }

    private static void fluidFace(IIcon icon, double res, double... p) {
        renderFluidQuad(new Vector3(p[0], p[1], p[2]), new Vector3(p[3], p[4], p[5]), new Vector3(p[6], p[7], p[8]), new Vector3(p[9], p[10], p[11]), icon, res);
    }

    public static boolean shouldRenderFluid(FluidStack stack) {
        return stack.amount > 0 && stack.getFluid() != null;
    }

    /** Sets blending, the fluid's colour and its texture atlas; returns its icon. {@link #postFluidRender} follows the drawing. */
    public static IIcon prepareFluidRender(FluidStack stack, int alpha) {
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        Fluid fluid = stack.getFluid();
        CCRenderState.setColour(fluid.getColor(stack) << 8 | alpha);
        TextureUtils.bindAtlas(fluid.getSpriteNumber());
        return TextureUtils.safeIcon(fluid.getIcon(stack));
    }

    public static void postFluidRender() {
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
    }

    public static double fluidDensityToAlpha(double density) {
        return Math.pow(density, 0.4);
    }

    /** The fluid in a tank with these bounds, filled to {@code density} (0 to 1): a liquid up to that height, a gas everywhere but thinner. */
    public static void renderFluidCuboid(FluidStack stack, Cuboid6 bound, double density, double res) {
        if (!shouldRenderFluid(stack)) return;
        int alpha = 255;
        if (stack.getFluid().isGaseous()) alpha = (int) (fluidDensityToAlpha(density) * 255);
        else bound.max.y = bound.min.y + (bound.max.y - bound.min.y) * density;
        IIcon icon = prepareFluidRender(stack, alpha);
        CCRenderState.startDrawing();
        renderFluidCuboid(bound, icon, res);
        CCRenderState.draw();
        postFluidRender();
    }

    /** As {@link #renderFluidCuboid(FluidStack, Cuboid6, double, double)}, for a gauge of a GUI. */
    public static void renderFluidGauge(FluidStack stack, Rectangle4i rect, double density, double res) {
        if (!shouldRenderFluid(stack)) return;
        int alpha = 255;
        if (stack.getFluid().isGaseous()) {
            alpha = (int) (fluidDensityToAlpha(density) * 255);
        } else {
            int height = (int) (rect.h * density);
            rect.y += rect.h - height;
            rect.h = height;
        }
        IIcon icon = prepareFluidRender(stack, alpha);
        CCRenderState.startDrawing();
        renderFluidQuad(new Vector3(rect.x, rect.y + rect.h, 0), new Vector3(rect.w, 0, 0), new Vector3(0, -rect.h, 0), icon, res);
        CCRenderState.draw();
        postFluidRender();
    }

    /** The item entity {@link #renderItemUniform} draws with; it is in no world. */
    private static legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem entityItem;

    public static void renderItemUniform(legacyconnector.v1_7_10.net.minecraft.item.ItemStack item) {
        renderItemUniform(item, 0);
    }

    /** Draws the item as it lies in the world but without bobbing, blocks as large as flat items; {@code spin} turns it. */
    public static void renderItemUniform(legacyconnector.v1_7_10.net.minecraft.item.ItemStack item, double spin) {
        boolean block = item.getItem() instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemBlock && legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks.renderItemIn3d(legacyconnector.v1_7_10.net.minecraft.block.Block.getBlockFromItem(item.getItem()).getRenderType());
        if (entityItem == null) entityItem = new legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem(null, 0, 0, 0, item);
        entityItem.setEntityItemStack(item);
        GL11.glPushMatrix();
        if (block) GL11.glScaled(2, 2, 2);
        GL11.glColor4f(1, 1, 1, 1);
        // 1.7.10's item renderer turned by a twentieth radian per tick; the library passed the angle as ticks
        GL11.glRotated(Math.toDegrees(spin * 9 / Math.PI / 20), 0, 1, 0);
        legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderItem.getInstance().doRender(entityItem, 0, block ? 0.09 : 0.06, 0, 0, 0);
        GL11.glPopMatrix();
    }
}
