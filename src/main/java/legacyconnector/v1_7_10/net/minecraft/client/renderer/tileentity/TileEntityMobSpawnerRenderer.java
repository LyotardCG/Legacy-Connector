package legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderManager;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.MobSpawnerBaseLogic;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityMobSpawner;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * Vanilla's renderer of the mob spawner: the spawner's mob, small and spinning in the cage. The modern game draws its own spawner blocks; this one
 * draws the spawners of mods (a {@link TileEntityMobSpawner} of their own, or a tile entity whose renderer calls {@link #func_147517_a}).
 */
public class TileEntityMobSpawnerRenderer extends TileEntitySpecialRenderer {
    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        if (!(te instanceof TileEntityMobSpawner spawner)) return;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef((float) x + 0.5F, (float) y, (float) z + 0.5F);
            func_147517_a(spawner.getSpawnerBaseLogic(), x, y, z, partialTicks);
        } finally {
            GL11.glPopMatrix();
        }
    }

    /** Draws the mob of a spawner logic; the matrix is at the middle of the block's floor. */
    public static void func_147517_a(MobSpawnerBaseLogic logic, double x, double y, double z, float partialTicks) {
        World world = logic.getSpawnerWorld();
        Entity entity = world == null ? null : logic.getEntityToRender();
        if (entity == null) return;
        entity.setWorld(world);
        float scale = 0.4375F;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(0.0F, 0.4F, 0.0F);
            GL11.glRotatef((float) (logic.field_98284_d + (logic.field_98287_c - logic.field_98284_d) * partialTicks) * 10.0F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(-30.0F, 1.0F, 0.0F, 0.0F);
            GL11.glTranslatef(0.0F, -0.4F, 0.0F);
            GL11.glScalef(scale, scale, scale);
            entity.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
            RenderManager.instance.renderEntityWithPosYaw(entity, 0.0D, 0.0D, 0.0D, 0.0F, partialTicks);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
