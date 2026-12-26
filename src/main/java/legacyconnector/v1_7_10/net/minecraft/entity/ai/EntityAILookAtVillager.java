package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityIronGolem;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager;

/** By day an iron golem holds out a poppy to a villager beside it, for twenty seconds. */
public class EntityAILookAtVillager extends EntityAIBase {
    private final EntityIronGolem theGolem;
    private EntityVillager theVillager;
    private int lookTime;

    public EntityAILookAtVillager(EntityIronGolem golem) {
        this.theGolem = golem;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        var world = Entity.mcc$get$worldObj(theGolem);
        if (!world.isDaytime() || theGolem.getRNG().nextInt(8000) != 0) return false;
        theVillager = (EntityVillager) world.findNearestEntityWithinAABB(EntityVillager.class, Entity.mcc$get$boundingBox(theGolem).expand(6.0D, 2.0D, 6.0D), theGolem);
        return theVillager != null;
    }

    @Override
    public boolean continueExecuting() {
        return lookTime > 0;
    }

    @Override
    public void startExecuting() {
        lookTime = 400;
        theGolem.setHoldingRose(true);
    }

    @Override
    public void resetTask() {
        theGolem.setHoldingRose(false);
        theVillager = null;
    }

    @Override
    public void updateTask() {
        theGolem.getLookHelper().setLookPositionWithEntity(theVillager, 30.0F, 30.0F);
        --lookTime;
    }
}
