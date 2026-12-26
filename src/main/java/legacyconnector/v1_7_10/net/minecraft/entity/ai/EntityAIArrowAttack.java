package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.IRangedAttackMob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;

/** Ranged attack at an interval while the target is in range (the host forwards to attackEntityWithRangedAttack). */
public class EntityAIArrowAttack extends GoalTask {
    public EntityAIArrowAttack(IRangedAttackMob attacker, double speed, int interval, float range) {
        this(attacker, speed, interval, interval, range);
    }

    /** 1.5.2 / 1.4.7 form: the speed is the absolute float speed of the mob (see {@link GoalTask#mcc$multiplier}). */
    public EntityAIArrowAttack(IRangedAttackMob attacker, float speed, int interval, float range) {
        this(attacker, speed, interval, interval, range);
    }

    public EntityAIArrowAttack(IRangedAttackMob attacker, float speed, int minInterval, int maxInterval, float range) {
        super((EntityLiving) attacker, 3, m -> m instanceof RangedAttackMob r ? new RangedAttackGoal(r, mcc$multiplier(m, speed), minInterval, maxInterval, range) : null);
    }

    public EntityAIArrowAttack(IRangedAttackMob attacker, double speed, int minInterval, int maxInterval, float range) {
        super((EntityLiving) attacker, 3, m -> m instanceof RangedAttackMob r ? new RangedAttackGoal(r, speed, minInterval, maxInterval, range) : null);
    }

    // ------------------------------------------------------------------ the 1.2.5 task

    /** 1.2.5: what the task shoots, 1 an arrow and 2 a snowball; 0 for the later form, where the attacker shoots itself. */
    private int mcc$projectile;
    private float mcc$speed;
    private int mcc$delay;
    private int mcc$untilShot;
    private int mcc$seenFor;
    private legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase mcc$target;

    /**
     * 1.2.5 {@code EntityAIArrowAttack(attacker, speed, projectile, delay)}: the task itself walks up to the target and shoots, at up to 10 blocks. Any mob can be
     * the attacker; there was no interface to implement.
     */
    public EntityAIArrowAttack(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase attacker, float speed, int projectile, int delay) {
        super((EntityLiving) attacker, 3, m -> null);
        this.mcc$old = true;
        this.mcc$speed = speed;
        this.mcc$projectile = projectile;
        this.mcc$delay = delay;
    }

    private boolean mcc$old;

    @Override
    public boolean shouldExecute() {
        if (!mcc$old) return super.shouldExecute();
        legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase target = owner.getAttackTarget();
        if (target == null) return false;
        mcc$target = target;
        return true;
    }

    @Override
    public boolean continueExecuting() {
        if (!mcc$old) return super.continueExecuting();
        return shouldExecute() || !owner.getNavigator().noPath();
    }

    @Override
    public boolean isInterruptible() {
        return mcc$old || super.isInterruptible();
    }

    @Override
    public void startExecuting() {
        if (!mcc$old) super.startExecuting();
    }

    @Override
    public void resetTask() {
        if (!mcc$old) super.resetTask();
        else mcc$target = null;
    }

    @Override
    public void updateTask() {
        if (!mcc$old) {
            super.updateTask();
            return;
        }
        var target = mcc$target;
        double distance = owner.getDistanceSq(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(target),
                legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$boundingBox(target).minY, legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(target));
        boolean sees = owner.getEntitySenses().canSee(target);
        mcc$seenFor = sees ? mcc$seenFor + 1 : 0;
        if (distance <= 100.0D && mcc$seenFor >= 20) owner.getNavigator().clearPathEntity();
        else owner.getNavigator().tryMoveToEntityLiving(target, mcc$moveSpeed());
        owner.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        mcc$untilShot = Math.max(mcc$untilShot - 1, 0);
        if (mcc$untilShot > 0 || distance > 100.0D || !sees) return;
        mcc$shoot(target);
        mcc$untilShot = mcc$delay;
    }

    /** The old speed is absolute, the navigator's is a multiplier of the mob's own (see {@link GoalTask#mcc$multiplier}). */
    private double mcc$moveSpeed() {
        return owner.mcc$entity instanceof net.minecraft.world.entity.PathfinderMob m ? mcc$multiplier(m, mcc$speed) : mcc$speed;
    }

    private void mcc$shoot(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase target) {
        var world = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$worldObj(owner);
        float pitch = 1.0F / (owner.getRNG().nextFloat() * 0.4F + 0.8F);
        if (mcc$projectile == 1) {
            var arrow = new legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityArrow(world, owner, target, 1.6F, 12.0F);
            world.playSoundAtEntity(owner, "random.bow", 1.0F, pitch);
            world.spawnEntityInWorld(arrow);
        } else if (mcc$projectile == 2) {
            var ball = new legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntitySnowball(world, owner);
            double dx = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(target) - legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(owner);
            double dy = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posY(target) + target.getEyeHeight() - 1.1F
                    - legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posY(ball);
            double dz = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(target) - legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(owner);
            float arc = legacyconnector.v1_7_10.net.minecraft.util.MathHelper.sqrt_double(dx * dx + dz * dz) * 0.2F;
            ball.setThrowableHeading(dx, dy + arc, dz, 1.6F, 12.0F);
            world.playSoundAtEntity(owner, "random.bow", 1.0F, pitch);
            world.spawnEntityInWorld(ball);
        }
    }
}
