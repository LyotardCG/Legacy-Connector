package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import legacyconnector.v1_7_10.net.minecraft.village.Village;
import legacyconnector.v1_7_10.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Goes inside through a door of the village at night and in the rain. */
public class EntityAIMoveIndoors extends EntityAIBase {
    private EntityCreature entityObj;
    private VillageDoorInfo doorInfo;
    private int insidePosX = -1;
    private int insidePosZ = -1;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIMoveIndoors(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving e) {
        this(mcc$creature(e));
    }

    public EntityAIMoveIndoors(EntityCreature entity) {
        entityObj = entity;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        World world = entityObj == null ? null : entityObj.mcc$world();
        if (world == null) return false;
        int x = MathHelper.floor_double(entityObj.mcc$x());
        int y = MathHelper.floor_double(entityObj.mcc$y());
        int z = MathHelper.floor_double(entityObj.mcc$z());
        // 1.6.4 and older: by day only in the rain, whatever the biome
        if (world.isDaytime() && !world.isRaining()
                && (legacyconnector.v1_6_4.net.minecraft.util.Ids.idEraClass(entityObj.getClass()) || world.getBiomeGenForCoords(x, z).canSpawnLightningBolt())) return false;
        if (World.mcc$get$provider(world).hasNoSky) return false;
        if (entityObj.getRNG().nextInt(50) != 0) return false;
        if (insidePosX != -1 && entityObj.getDistanceSq(insidePosX, entityObj.mcc$y(), insidePosZ) < 4.0D) return false;
        Village village = World.mcc$get$villageCollectionObj(world).findNearestVillage(x, y, z, 14);
        if (village == null) return false;
        doorInfo = village.findNearestDoorUnrestricted(x, y, z);
        return doorInfo != null;
    }

    @Override
    public boolean continueExecuting() {
        return !entityObj.getNavigator().noPath();
    }

    @Override
    public void startExecuting() {
        insidePosX = -1;
        double x = doorInfo.getInsidePosX() + 0.5D;
        double y = doorInfo.getInsidePosY();
        double z = doorInfo.getInsidePosZ() + 0.5D;
        if (entityObj.getDistanceSq(doorInfo.getInsidePosX(), doorInfo.posY, doorInfo.getInsidePosZ()) > 256.0D) {
            Vec3 way = RandomPositionGenerator.findRandomTargetBlockTowards(entityObj, 14, 3, Vec3.createVectorHelper(x, y, z));
            if (way != null) entityObj.getNavigator().tryMoveToXYZ(way.xCoord, way.yCoord, way.zCoord, 1.0D);
        } else {
            entityObj.getNavigator().tryMoveToXYZ(x, y, z, 1.0D);
        }
    }

    @Override
    public void resetTask() {
        insidePosX = doorInfo.getInsidePosX();
        insidePosZ = doorInfo.getInsidePosZ();
        doorInfo = null;
    }
}
