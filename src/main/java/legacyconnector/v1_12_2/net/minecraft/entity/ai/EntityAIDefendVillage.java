package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityCreeper;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIronGolem;

/** An iron golem goes for whoever attacked its village, and now and then for a player the village hates. */
public class EntityAIDefendVillage extends EntityAITarget {
    EntityIronGolem irongolem;
    EntityLivingBase villageAgressorTarget;

    public EntityAIDefendVillage(EntityIronGolem ironGolemIn) {
        super(ironGolemIn, false, true);
        this.irongolem = ironGolemIn;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        var village = irongolem.getVillage();
        if (village == null) return false;
        villageAgressorTarget = village.findNearestVillageAggressor(irongolem);
        if (villageAgressorTarget instanceof EntityCreeper) return false;
        if (isSuitableTarget(villageAgressorTarget, false)) return true;
        if (taskOwner.getRNG().nextInt(20) != 0) return false;
        villageAgressorTarget = village.getNearestTargetPlayer(irongolem);
        return isSuitableTarget(villageAgressorTarget, false);
    }

    @Override
    public void startExecuting() {
        irongolem.setAttackTarget(villageAgressorTarget);
        super.startExecuting();
    }
}
