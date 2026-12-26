package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Runs to a random spot while something hurt it lately, and to the nearest water while it burns. */
public class EntityAIPanic extends EntityAIBase {
    protected final EntityCreature creature;
    protected double speed;
    protected double randPosX;
    protected double randPosY;
    protected double randPosZ;

    public EntityAIPanic(EntityCreature creature, double speed) {
        this.creature = creature;
        this.speed = speed;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (creature.getRevengeTarget() == null && !creature.isBurning()) return false;
        if (creature.isBurning()) {
            BlockPos water = getRandPos(Entity.mcc$get$world(creature), creature, 5, 4);
            if (water != null) {
                randPosX = water.getX();
                randPosY = water.getY();
                randPosZ = water.getZ();
                return true;
            }
        }
        return findRandomPosition();
    }

    protected boolean findRandomPosition() {
        var v = RandomPositionGenerator.findRandomTarget(creature, 5, 4);
        if (v == null) return false;
        randPosX = v.x;
        randPosY = v.y;
        randPosZ = v.z;
        return true;
    }

    @Override
    public void startExecuting() {
        creature.getNavigator().tryMoveToXYZ(randPosX, randPosY, randPosZ, speed);
    }

    @Override
    public boolean shouldContinueExecuting() {
        return !creature.getNavigator().noPath();
    }

    /** The nearest water block within the ranges (a burning mob runs there), or null. */
    protected BlockPos getRandPos(World world, Entity entity, int horizontalRange, int verticalRange) {
        if (world == null || entity == null) return null;
        BlockPos origin = new BlockPos(entity);
        int x0 = origin.getX(), y0 = origin.getY(), z0 = origin.getZ();
        float best = horizontalRange * horizontalRange * verticalRange * 2;
        BlockPos found = null;
        var at = new BlockPos.MutableBlockPos();
        for (int x = x0 - horizontalRange; x <= x0 + horizontalRange; ++x) {
            for (int y = y0 - verticalRange; y <= y0 + verticalRange; ++y) {
                for (int z = z0 - horizontalRange; z <= z0 + horizontalRange; ++z) {
                    at.setPos(x, y, z);
                    if (world.getBlockState(at).getMaterial() != Material.WATER) continue;
                    float d = (x - x0) * (x - x0) + (y - y0) * (y - y0) + (z - z0) * (z - z0);
                    if (d < best) {
                        best = d;
                        found = new BlockPos(x, y, z);
                    }
                }
            }
        }
        return found;
    }
}
