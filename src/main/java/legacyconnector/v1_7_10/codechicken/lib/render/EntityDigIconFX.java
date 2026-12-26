package legacyconnector.v1_7_10.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.particle.EffectRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.particle.EntityFX;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A chip of an icon of the block atlas, for the particles of a part of a block that is hit or broken. */
public class EntityDigIconFX extends EntityFX {
    public EntityDigIconFX(World world, double x, double y, double z, double dx, double dy, double dz, IIcon icon) {
        super(world, x, y, z, dx, dy, dz);
        particleIcon = icon;
        particleGravity = 1;
        particleRed = particleGreen = particleBlue = 0.6F;
        particleScale /= 2;
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    public void setScale(float scale) {
        particleScale = scale;
    }

    public float getScale() {
        return particleScale;
    }

    public void setMaxAge(int age) {
        particleMaxAge = age;
    }

    public int getMaxAge() {
        return particleMaxAge;
    }

    @Override
    public void renderParticle(Tessellator t, float partialTicks, float rx, float rxz, float rz, float ryz, float rxy) {
        mcc$renderIconPiece(t, partialTicks, rx, rxz, rz, ryz, rxy);
    }

    /** One chip somewhere on the side of the box (in world coordinates) that is being hit. */
    public static void addBlockHitEffects(World world, Cuboid6 bounds, int side, IIcon icon, EffectRenderer effects) {
        double border = 0.1;
        Vector3 pos = bounds.max.copy().subtract(bounds.min).subtract(2 * border);
        pos.multiply(world.rand.nextDouble(), world.rand.nextDouble(), world.rand.nextDouble()).add(bounds.min).add(border);
        Vector3 edge = side % 2 == 0 ? bounds.min : bounds.max;
        pos.setSide(side, edge.getSide(side) + (side % 2 == 0 ? -border : border));
        effects.addEffect(new EntityDigIconFX(world, pos.x, pos.y, pos.z, 0, 0, 0, icon).multiplyVelocity(0.2F).multipleParticleScaleBy(0.6F));
    }

    /** Chips from all over the box (in world coordinates), four to a block's length, that fly away from its middle. */
    public static void addBlockDestroyEffects(World world, Cuboid6 bounds, IIcon[] icons, EffectRenderer effects) {
        Vector3 size = bounds.max.copy().subtract(bounds.min);
        Vector3 center = bounds.min.copy().add(bounds.max).multiply(0.5);
        Vector3 count = size.copy().multiply(4).ceil();
        for (int i = 0; i < count.x; i++) {
            for (int j = 0; j < count.y; j++) {
                for (int k = 0; k < count.z; k++) {
                    double x = bounds.min.x + (i + 0.5) * size.x / count.x;
                    double y = bounds.min.y + (j + 0.5) * size.y / count.y;
                    double z = bounds.min.z + (k + 0.5) * size.z / count.z;
                    effects.addEffect(new EntityDigIconFX(world, x, y, z, x - center.x, y - center.y, z - center.z, icons[world.rand.nextInt(icons.length)]));
                }
            }
        }
    }
}
