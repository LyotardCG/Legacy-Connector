package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.IRangedAttackMob;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBow;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;

/** 1.12.2: walks up to its target until it has seen it for a second within reach, then circles it, draws the bow for a second and shoots. */
public class EntityAIAttackRangedBow extends EntityAIBase {
    private final EntityMob entity;
    private final double moveSpeedAmp;
    private int attackCooldown;
    private final float maxAttackDistance;
    private int attackTime = -1;
    private int seeTime;
    private boolean strafingClockwise;
    private boolean strafingBackwards;
    private int strafingTime = -1;

    public EntityAIAttackRangedBow(EntityMob mob, double speed, int attackCooldown, float maxAttackDistance) {
        this.entity = mob;
        this.moveSpeedAmp = speed;
        this.attackCooldown = attackCooldown;
        this.maxAttackDistance = maxAttackDistance * maxAttackDistance;
        setMutexBits(3);
    }

    public void setAttackCooldown(int cooldown) {
        this.attackCooldown = cooldown;
    }

    @Override
    public boolean shouldExecute() {
        return entity.getAttackTarget() != null && isBowInMainhand();
    }

    protected boolean isBowInMainhand() {
        var held = entity.getHeldItemMainhand();
        return !held.isEmpty() && held.getItem() instanceof ItemBow;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return (shouldExecute() || !entity.getNavigator().noPath()) && isBowInMainhand();
    }

    @Override
    public void startExecuting() {
        super.startExecuting();
        ((IRangedAttackMob) entity).setSwingingArms(true);
    }

    @Override
    public void resetTask() {
        super.resetTask();
        ((IRangedAttackMob) entity).setSwingingArms(false);
        seeTime = 0;
        attackTime = -1;
        entity.resetActiveHand();
    }

    @Override
    public void updateTask() {
        EntityLivingBase target = entity.getAttackTarget();
        if (target == null) return;
        double distance = entity.getDistanceSq(target.mcc$x(), target.getEntityBoundingBox().minY, target.mcc$z());
        boolean sees = entity.getEntitySenses().canSee(target);
        if (sees != seeTime > 0) seeTime = 0;
        if (sees) ++seeTime;
        else --seeTime;
        if (distance <= maxAttackDistance && seeTime >= 20) {
            entity.getNavigator().clearPath();
            ++strafingTime;
        } else {
            entity.getNavigator().tryMoveToEntityLiving(target, moveSpeedAmp);
            strafingTime = -1;
        }
        if (strafingTime >= 20) {
            if (entity.getRNG().nextFloat() < 0.3D) strafingClockwise = !strafingClockwise;
            if (entity.getRNG().nextFloat() < 0.3D) strafingBackwards = !strafingBackwards;
            strafingTime = 0;
        }
        if (strafingTime > -1) {
            if (distance > maxAttackDistance * 0.75F) strafingBackwards = false;
            else if (distance < maxAttackDistance * 0.25F) strafingBackwards = true;
            entity.getMoveHelper().strafe(strafingBackwards ? -0.5F : 0.5F, strafingClockwise ? 0.5F : -0.5F);
            entity.faceEntity(target, 30.0F, 30.0F);
        } else {
            entity.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        }
        if (entity.isHandActive()) {
            if (!sees && seeTime < -60) {
                entity.resetActiveHand();
            } else if (sees) {
                int drawn = entity.getItemInUseMaxCount();
                if (drawn >= 20) {
                    entity.resetActiveHand();
                    ((IRangedAttackMob) entity).attackEntityWithRangedAttack(target, ItemBow.getArrowVelocity(drawn));
                    attackTime = attackCooldown;
                }
            }
        } else if (--attackTime <= 0 && seeTime >= -60) {
            entity.setActiveHand(EnumHand.MAIN_HAND);
        }
    }
}
