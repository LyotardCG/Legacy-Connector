package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathEntity;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathNavigate;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import legacyconnector.v1_7_10.net.minecraft.village.Village;
import legacyconnector.v1_7_10.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Walks from door to door of the village the entity is in (zombies at night, golems at any time). */
public class EntityAIMoveThroughVillage extends EntityAIBase {
    private EntityCreature theEntity;
    private double movementSpeed;
    private PathEntity entityPathNavigate;
    private VillageDoorInfo doorInfo;
    private boolean isNocturnal;
    /** The doors visited last, up to 16. */
    private List<VillageDoorInfo> doorList = new ArrayList<>();

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIMoveThroughVillage(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving e, float speed, boolean n) {
        this(mcc$creature(e), (double) speed, n);
    }

    public EntityAIMoveThroughVillage(EntityCreature entity, double speed, boolean nightOnly) {
        theEntity = entity;
        movementSpeed = speed;
        isNocturnal = nightOnly;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        World world = theEntity == null ? null : theEntity.mcc$world();
        if (world == null) return false;
        if (doorList.size() > 15) doorList.remove(0);
        if (isNocturnal && world.isDaytime()) return false;
        Village village = World.mcc$get$villageCollectionObj(world).findNearestVillage(MathHelper.floor_double(theEntity.mcc$x()),
                MathHelper.floor_double(theEntity.mcc$y()), MathHelper.floor_double(theEntity.mcc$z()), 0);
        if (village == null) return false;
        doorInfo = mcc$nextDoor(village);
        if (doorInfo == null) return false;
        entityPathNavigate = mcc$pathWithClosedDoors(doorInfo.posX, doorInfo.posY, doorInfo.posZ);
        if (entityPathNavigate != null) return true;
        Vec3 way = RandomPositionGenerator.findRandomTargetBlockTowards(theEntity, 10, 7, Vec3.createVectorHelper(doorInfo.posX, doorInfo.posY, doorInfo.posZ));
        if (way == null) return false;
        entityPathNavigate = mcc$pathWithClosedDoors(way.xCoord, way.yCoord, way.zCoord);
        return entityPathNavigate != null;
    }

    private PathEntity mcc$pathWithClosedDoors(double x, double y, double z) {
        PathNavigate navigator = theEntity.getNavigator();
        boolean breaks = navigator.getCanBreakDoors();
        navigator.setBreakDoors(false);
        PathEntity path = navigator.getPathToXYZ(x, y, z);
        navigator.setBreakDoors(breaks);
        return path;
    }

    @Override
    public boolean continueExecuting() {
        if (theEntity.getNavigator().noPath()) return false;
        float reach = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$width(theEntity) + 4.0F;
        return theEntity.getDistanceSq(doorInfo.posX, doorInfo.posY, doorInfo.posZ) > (double) (reach * reach);
    }

    @Override
    public void startExecuting() {
        theEntity.getNavigator().setPath(entityPathNavigate, movementSpeed);
    }

    @Override
    public void resetTask() {
        if (theEntity.getNavigator().noPath() || theEntity.getDistanceSq(doorInfo.posX, doorInfo.posY, doorInfo.posZ) < 16.0D) doorList.add(doorInfo);
    }

    /** The nearest door that was not visited lately. */
    private VillageDoorInfo mcc$nextDoor(Village village) {
        VillageDoorInfo best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (VillageDoorInfo door : village.getVillageDoorInfoList()) {
            int distance = door.getDistanceSquared(MathHelper.floor_double(theEntity.mcc$x()), MathHelper.floor_double(theEntity.mcc$y()),
                    MathHelper.floor_double(theEntity.mcc$z()));
            if (distance >= bestDistance || mcc$visited(door)) continue;
            best = door;
            bestDistance = distance;
        }
        return best;
    }

    private boolean mcc$visited(VillageDoorInfo door) {
        for (VillageDoorInfo seen : doorList) {
            if (door.posX == seen.posX && door.posY == seen.posY && door.posZ == seen.posZ) return true;
        }
        return false;
    }
}
