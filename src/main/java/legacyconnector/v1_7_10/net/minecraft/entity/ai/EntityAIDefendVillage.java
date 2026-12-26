package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityIronGolem;
import legacyconnector.v1_7_10.net.minecraft.village.Village;

/** An iron golem goes for whoever attacks its village, and now and then for a player the village thinks badly of. */
public class EntityAIDefendVillage extends EntityAITarget {
    private final EntityIronGolem irongolem;
    private EntityLivingBase villageAgressorTarget;

    public EntityAIDefendVillage(EntityIronGolem golem) {
        super(golem, false, true);
        this.irongolem = golem;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        Village village = irongolem.getVillage();
        if (village == null) return false;
        villageAgressorTarget = village.findNearestVillageAggressor(irongolem);
        if (isSuitableTarget(villageAgressorTarget, false)) return true;
        if (taskOwner.getRNG().nextInt(20) != 0) return false;
        villageAgressorTarget = village.func_82685_c(irongolem);
        return isSuitableTarget(villageAgressorTarget, false);
    }

    @Override
    public void startExecuting() {
        irongolem.setAttackTarget(villageAgressorTarget);
        super.startExecuting();
    }
}
