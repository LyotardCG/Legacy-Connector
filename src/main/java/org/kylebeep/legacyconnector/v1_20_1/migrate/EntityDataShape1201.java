package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.DataItem;
import net.minecraft.world.entity.Entity;

/**
 * {@code SynchedEntityData} as 1.14 to 1.20.1 built it: from the entity alone, filled by {@code define}. 1.21.1's constructor takes the finished items.
 */
public final class EntityDataShape1201 {
    private EntityDataShape1201() {}

    /**
     * The items for the super call of a mod subclass that takes the place of an entity's data and passes calls on to it: the entity's own items, so that
     * what the game reads without a method the subclass overrides ({@code getNonDefaultValues}) is the entity's data. Empty while the entity has none.
     */
    public static DataItem<?>[] itemsOf(Entity entity) {
        SynchedEntityData data = entity == null ? null : entity.getEntityData();
        return data == null ? new DataItem<?>[0] : data.itemsById;
    }

    /** {@code new SynchedEntityData(entity)}: nothing defined yet. */
    public static SynchedEntityData empty(Entity entity) {
        return new SynchedEntityData(entity, new DataItem<?>[0]);
    }

    /** {@code isEmpty()}: no value defined. */
    public static boolean isEmpty(SynchedEntityData data) {
        for (DataItem<?> item : data.itemsById) if (item != null) return false;
        return true;
    }
}
