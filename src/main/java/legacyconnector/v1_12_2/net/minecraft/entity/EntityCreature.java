package legacyconnector.v1_12_2.net.minecraft.entity;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.entity.PathfinderMob;

/** 1.12.2 EntityCreature: path weights and the home area (the modern restriction of the mob). */
public abstract class EntityCreature extends EntityLiving implements org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat.FieldSync {
    public static final java.util.UUID FLEEING_SPEED_MODIFIER_UUID = java.util.UUID.fromString("E199AD21-BA8A-4C53-8D13-6182D5C69D3A");
    private BlockPos mcc$homePosition = BlockPos.ORIGIN;
    private float maximumHomeDistance = -1.0F;

    public EntityCreature(World world) {
        super(world);
    }

    protected EntityCreature(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    private PathfinderMob mcc$creature() {
        return mcc$entity instanceof PathfinderMob m ? m : null;
    }

    /** What walking through water costs again once a mob that avoided or liked it stops (1.12.2 took it from {@code PathNodeType.WATER}, 8). */
    private final float restoreWaterCost = legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNodeType.WATER.getPriority();

    @Override
    public void mcc$beforeFieldRead(java.lang.reflect.Field field) {
        if (field.getDeclaringClass() == EntityCreature.class && field.getName().equals("maximumHomeDistance")) {
            PathfinderMob mob = mcc$creature();
            if (mob != null) maximumHomeDistance = mob.getRestrictRadius();
        }
    }

    @Override
    public void mcc$afterFieldWrite(java.lang.reflect.Field field) {
        if (field.getDeclaringClass() == EntityCreature.class && field.getName().equals("maximumHomeDistance")) {
            PathfinderMob mob = mcc$creature();
            if (mob != null) ((org.kylebeep.legacyconnector.mixin.MobRestrictionAccess) mob).legacyconnector$setRestrictRadius(maximumHomeDistance);
        }
    }

    public float getBlockPathWeight(BlockPos pos) {
        PathfinderMob m = mcc$creature();
        if (m != null && !mcc$hosted()) return m.getWalkTargetValue(pos.mcc$modern());
        return 0.0F;
    }

    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() && getBlockPathWeight(new BlockPos(mcc$x(), getEntityBoundingBox().minY, mcc$z())) >= 0.0F;
    }

    public boolean hasPath() {
        return !getNavigator().noPath();
    }

    public boolean isWithinHomeDistanceCurrentPosition() {
        return isWithinHomeDistanceFromPosition(new BlockPos(this));
    }

    public boolean isWithinHomeDistanceFromPosition(BlockPos pos) {
        PathfinderMob m = mcc$creature();
        if (m != null) return m.isWithinRestriction(pos.mcc$modern());
        return maximumHomeDistance == -1.0F || mcc$homePosition.distanceSq(pos) < maximumHomeDistance * maximumHomeDistance;
    }

    public void setHomePosAndDistance(BlockPos pos, int distance) {
        mcc$homePosition = pos;
        maximumHomeDistance = distance;
        PathfinderMob m = mcc$creature();
        if (m != null) m.restrictTo(pos.mcc$modern(), distance);
    }

    public BlockPos getHomePosition() {
        PathfinderMob m = mcc$creature();
        return m != null ? BlockPos.mcc$of(m.getRestrictCenter()) : mcc$homePosition;
    }

    public float getMaximumHomeDistance() {
        PathfinderMob m = mcc$creature();
        return m != null ? m.getRestrictRadius() : maximumHomeDistance;
    }

    public void detachHome() {
        maximumHomeDistance = -1.0F;
        PathfinderMob m = mcc$creature();
        if (m != null) m.clearRestriction();
    }

    public boolean hasHome() {
        PathfinderMob m = mcc$creature();
        return m != null ? m.hasRestriction() : maximumHomeDistance != -1.0F;
    }

    protected double followLeashSpeed() {
        return 1.0D;
    }

    protected void onLeashDistance(float distance) {
    }

    /** A mod's own creature on a lead: it stays within 5 blocks of the holder, walks after it, is pulled from 6 blocks on and breaks free at 10. */
    @Override
    protected void updateLeashedState() {
        super.updateLeashedState();
        if (!mcc$hosted() || !getLeashed()) return;
        Entity holder = getLeashHolder();
        if (holder == null || mcc$get$world(holder) != mcc$get$world(this)) return;
        setHomePosAndDistance(new BlockPos((int) mcc$get$posX(holder), (int) mcc$get$posY(holder), (int) mcc$get$posZ(holder)), 5);
        float distance = getDistance(holder);
        if (this instanceof legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityTameable pet && pet.isSitting()) {
            if (distance > 10.0F) clearLeashed(true, true);
            return;
        }
        onLeashDistance(distance);
        if (distance > 10.0F) {
            clearLeashed(true, true);
            tasks.disableControlFlag(1);
        } else if (distance > 6.0F) {
            double x = (mcc$get$posX(holder) - mcc$get$posX(this)) / distance;
            double y = (mcc$get$posY(holder) - mcc$get$posY(this)) / distance;
            double z = (mcc$get$posZ(holder) - mcc$get$posZ(this)) / distance;
            mcc$set$motionX(this, mcc$get$motionX(this) + x * Math.abs(x) * 0.4D);
            mcc$set$motionY(this, mcc$get$motionY(this) + y * Math.abs(y) * 0.4D);
            mcc$set$motionZ(this, mcc$get$motionZ(this) + z * Math.abs(z) * 0.4D);
        } else {
            tasks.enableControlFlag(1);
            var way = new legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d(mcc$get$posX(holder) - mcc$get$posX(this), mcc$get$posY(holder) - mcc$get$posY(this),
                    mcc$get$posZ(holder) - mcc$get$posZ(this)).normalize().scale(Math.max(distance - 2.0F, 0.0F));
            getNavigator().tryMoveToXYZ(mcc$get$posX(this) + way.x, mcc$get$posY(this) + way.y, mcc$get$posZ(this) + way.z, followLeashSpeed());
        }
    }
}
