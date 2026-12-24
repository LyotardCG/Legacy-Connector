package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SyncedDataHolder;
import net.minecraft.network.syncher.SynchedEntityData;
import org.junit.jupiter.api.Test;

/**
 * 1.16's {@code define} on an entity that already exists (a mod's {@code EntityConstructing} handler, Pixelmon 9's player data): the entry is added
 * to the entity's data. Growing the array needs the accessor mixin, which unit tests do not apply, so this covers an id inside the array.
 */
class LegacyEntityDataLateTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        MigrateContextResetTest.bootstrapMinecraft();
    }

    private static final SyncedDataHolder HOLDER = new SyncedDataHolder() {
        @Override
        public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        }

        @Override
        public void onSyncedDataUpdated(List<SynchedEntityData.DataValue<?>> values) {
        }
    };

    @Test
    void anIdTheEntityLacksIsAddedWithTheValueAsItsDefault() {
        EntityDataAccessor<Integer> a = new EntityDataAccessor<>(1, EntityDataSerializers.INT);
        SynchedEntityData data = new SynchedEntityData(HOLDER, new SynchedEntityData.DataItem<?>[2]);
        assertTrue(LegacyEntityData.defineLate(data, a, 7));
        assertEquals(7, data.get(a));
        data.set(a, 9);
        assertEquals(9, data.get(a));
        assertFalse(LegacyEntityData.defineLate(data, a, 3), "an id the entity holds is set by the caller, not defined again");
        assertEquals(9, data.get(a));
    }
}
