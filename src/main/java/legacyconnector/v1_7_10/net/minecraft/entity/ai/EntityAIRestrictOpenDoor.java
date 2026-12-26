package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.village.Village;
import legacyconnector.v1_7_10.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Keeps an entity that stands inside a door of the village at night from going out through doors. */
public class EntityAIRestrictOpenDoor extends EntityAIBase {
    private EntityCreature entityObj;
    private VillageDoorInfo frontDoor;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIRestrictOpenDoor(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving e) {
        this(mcc$creature(e));
    }

    public EntityAIRestrictOpenDoor(EntityCreature entity) {
        entityObj = entity;
    }

    @Override
    public boolean shouldExecute() {
        World world = entityObj == null ? null : entityObj.mcc$world();
        if (world == null || world.isDaytime()) return false;
        int x = MathHelper.floor_double(entityObj.mcc$x());
        int y = MathHelper.floor_double(entityObj.mcc$y());
        int z = MathHelper.floor_double(entityObj.mcc$z());
        Village village = World.mcc$get$villageCollectionObj(world).findNearestVillage(x, y, z, 16);
        if (village == null) return false;
        frontDoor = village.findNearestDoor(x, y, z);
        return frontDoor != null && frontDoor.getInsideDistanceSquare(x, y, z) < 2.25D;
    }

    @Override
    public boolean continueExecuting() {
        if (entityObj.mcc$world().isDaytime()) return false;
        return !frontDoor.isDetachedFromVillageFlag
                && frontDoor.isInside(MathHelper.floor_double(entityObj.mcc$x()), MathHelper.floor_double(entityObj.mcc$z()));
    }

    @Override
    public void startExecuting() {
        entityObj.getNavigator().setBreakDoors(false);
        entityObj.getNavigator().setEnterDoors(false);
    }

    @Override
    public void resetTask() {
        entityObj.getNavigator().setBreakDoors(true);
        entityObj.getNavigator().setEnterDoors(true);
        frontDoor = null;
    }

    @Override
    public void updateTask() {
        frontDoor.incrementDoorOpeningRestrictionCounter();
    }
}
