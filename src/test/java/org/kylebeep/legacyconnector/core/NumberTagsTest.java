package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** A whole number read from a float or double tag is rounded down, as in 1.7.10 and 1.12.2 (only the long of a float tag is cut). */
class NumberTagsTest {
    @Test
    void theyRoundDown() {
        var d = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagDouble(-0.5D);
        assertArrayEquals(new long[] {-1, -1, -1, -1}, new long[] {d.getLong(), d.getInt(), d.getShort(), d.getByte()});
        var f = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagFloat(-0.5F);
        assertArrayEquals(new long[] {0, -1, -1, -1}, new long[] {f.getLong(), f.getInt(), f.getShort(), f.getByte()});
        var d7 = new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagDouble(-0.5D);
        assertArrayEquals(new long[] {-1, -1, -1, -1}, new long[] {d7.getLong(), d7.getInt(), d7.getShort(), d7.getByte()});
        var f7 = new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagFloat(-0.5F);
        assertArrayEquals(new long[] {0, -1, -1, -1}, new long[] {f7.getLong(), f7.getInt(), f7.getShort(), f7.getByte()});
    }
}
