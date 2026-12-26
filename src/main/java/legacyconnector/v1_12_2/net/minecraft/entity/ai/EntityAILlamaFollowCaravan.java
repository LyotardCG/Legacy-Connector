package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import static legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posX;
import static legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posY;
import static legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posZ;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;

/** A llama joins the end of the caravan behind a leashed one, up to eight before it, and walks after the one ahead. */
public class EntityAILlamaFollowCaravan extends EntityAIBase {
    public EntityLlama llama;
    private double speedModifier;
    private int distCheckCounter;

    public EntityAILlamaFollowCaravan(EntityLlama llama, double speed) {
        this.llama = llama;
        this.speedModifier = speed;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (llama.getLeashed() || llama.inCaravan()) return false;
        List<? extends EntityLlama> near = Entity.mcc$get$world(llama).getEntitiesWithinAABB(llama.getClass(), llama.getEntityBoundingBox().grow(9.0D, 4.0D, 9.0D));
        EntityLlama best = null;
        double closest = Double.MAX_VALUE;
        for (EntityLlama other : near) {
            if (!other.inCaravan() || other.hasCaravanTrail()) continue;
            double distance = llama.getDistanceSq(other);
            if (distance > closest) continue;
            closest = distance;
            best = other;
        }
        if (best == null) {
            for (EntityLlama other : near) {
                if (!other.getLeashed() || other.hasCaravanTrail()) continue;
                double distance = llama.getDistanceSq(other);
                if (distance > closest) continue;
                closest = distance;
                best = other;
            }
        }
        if (best == null || closest < 4.0D || !best.getLeashed() && !firstIsLeashed(best, 1)) return false;
        llama.joinCaravan(best);
        return true;
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (!llama.inCaravan() || !llama.getCaravanHead().isEntityAlive() || !firstIsLeashed(llama, 0)) return false;
        if (llama.getDistanceSq(llama.getCaravanHead()) > 676.0D) {
            if (speedModifier <= 3.0D) {
                speedModifier *= 1.2D;
                distCheckCounter = 40;
                return true;
            }
            if (distCheckCounter == 0) return false;
        }
        if (distCheckCounter > 0) distCheckCounter--;
        return true;
    }

    @Override
    public void resetTask() {
        llama.leaveCaravan();
        speedModifier = 2.1D;
    }

    @Override
    public void updateTask() {
        if (!llama.inCaravan()) return;
        EntityLlama head = llama.getCaravanHead();
        double distance = llama.getDistance(head);
        Vec3d way = new Vec3d(mcc$get$posX(head) - mcc$get$posX(llama), mcc$get$posY(head) - mcc$get$posY(llama), mcc$get$posZ(head) - mcc$get$posZ(llama))
                .normalize().scale(Math.max(distance - 2.0D, 0.0D));
        llama.getNavigator().tryMoveToXYZ(mcc$get$posX(llama) + way.x, mcc$get$posY(llama) + way.y, mcc$get$posZ(llama) + way.z, speedModifier);
    }

    private boolean firstIsLeashed(EntityLlama from, int count) {
        if (count > 8 || !from.inCaravan()) return false;
        return from.getCaravanHead().getLeashed() || firstIsLeashed(from.getCaravanHead(), count + 1);
    }
}
