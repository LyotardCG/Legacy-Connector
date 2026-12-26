package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

/** 1.12.2's weather list held only what was still there (#659: it only ever grew). */
class WeatherEffects1122Test {
    private static final class Bolt extends Entity {
        Bolt() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    @Test
    void theDeadLeaveTheList() {
        Bolt over = new Bolt(), striking = new Bolt();
        Entity.mcc$set$isDead(over, true);
        List<Entity> effects = new ArrayList<>(List.of(over, striking));
        assertFalse(WeatherEffects1122.prune(effects));
        assertEquals(List.of(striking), effects);
        Entity.mcc$set$isDead(striking, true);
        assertTrue(WeatherEffects1122.prune(effects));
    }
}
