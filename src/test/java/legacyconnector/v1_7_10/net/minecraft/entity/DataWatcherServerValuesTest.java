package legacyconnector.v1_7_10.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** 1.7.10's client marked values received from the server as a change: entities poll {@code hasChanges} and reload their state. */
class DataWatcherServerValuesTest {
    @Test
    void valuesFromTheServerMarkTheWatcherChanged() {
        DataWatcher watcher = new DataWatcher(null);
        watcher.addObject(20, Byte.valueOf((byte) 7));
        watcher.func_111144_e();
        assertFalse(watcher.hasChanges());

        CompoundTag tag = new CompoundTag();
        tag.putByte("20", (byte) 3);
        watcher.mcc$fromTag(tag);

        assertEquals(3, watcher.getWatchableObjectByte(20));
        assertTrue(watcher.hasChanges());
        watcher.func_111144_e();
        assertFalse(watcher.hasChanges());
    }

    @Test
    void anUnchangedValueIsNoChange() {
        DataWatcher watcher = new DataWatcher(null);
        watcher.addObject(20, Byte.valueOf((byte) 7));
        watcher.func_111144_e();

        CompoundTag tag = new CompoundTag();
        tag.putByte("20", (byte) 7);
        watcher.mcc$fromTag(tag);

        assertFalse(watcher.hasChanges());
    }
}
