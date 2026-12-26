package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;

/** An untamed horse with a rider runs around trying to throw them off; it gains temper and gets tamed when it fails. */
public class EntityAIRunAroundLikeCrazy extends EntityAIBase {
    private final EntityHorse horseHost;
    private final double field_111178_b;
    private double field_111179_c;
    private double field_111176_d;
    private double field_111177_e;

    public EntityAIRunAroundLikeCrazy(EntityHorse horse, double speed) {
        this.horseHost = horse;
        this.field_111178_b = speed;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (horseHost.isTame() || Entity.mcc$get$riddenByEntity(horseHost) == null) return false;
        Vec3 spot = RandomPositionGenerator.findRandomTarget(horseHost, 5, 4);
        if (spot == null) return false;
        field_111179_c = spot.xCoord;
        field_111176_d = spot.yCoord;
        field_111177_e = spot.zCoord;
        return true;
    }

    @Override
    public void startExecuting() {
        horseHost.getNavigator().tryMoveToXYZ(field_111179_c, field_111176_d, field_111177_e, field_111178_b);
    }

    @Override
    public boolean continueExecuting() {
        return !horseHost.getNavigator().noPath() && Entity.mcc$get$riddenByEntity(horseHost) != null;
    }

    @Override
    public void updateTask() {
        if (horseHost.getRNG().nextInt(50) != 0) return;
        Entity rider = Entity.mcc$get$riddenByEntity(horseHost);
        var world = Entity.mcc$get$worldObj(horseHost);
        if (rider instanceof EntityPlayer player) {
            int temper = horseHost.getTemper(), most = horseHost.getMaxTemper();
            if (most > 0 && horseHost.getRNG().nextInt(most) < temper) {
                horseHost.setTamedBy(player);
                world.setEntityState(horseHost, (byte) 7);
                return;
            }
            horseHost.increaseTemper(5);
        }
        rider.mountEntity(null);
        horseHost.makeHorseRearWithSound();
        world.setEntityState(horseHost, (byte) 6);
    }
}
