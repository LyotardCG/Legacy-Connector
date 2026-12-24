package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.util.BitStorage;
import net.minecraft.util.SimpleBitStorage;

/**
 * 1.16's {@code new BitStorage(bits, size[, data])}: 1.18 made {@code BitStorage} an interface and the packed array its {@code SimpleBitStorage}
 * (same packing: no value spans two longs since 1.16), so the old constructors build one. Stage A1 rows in {@code forward/1.16.5/mc-calls.tsv},
 * "bit storage (round 10, fork B)". They return the interface: the rows keep the constructor's descriptor and type the result as the old class, now {@code BitStorage}.
 */
public final class BitStorage1165 {
    private BitStorage1165() {}

    public static BitStorage create(int bits, int size) {
        return new SimpleBitStorage(bits, size);
    }

    public static BitStorage create(int bits, int size, long[] data) {
        return new SimpleBitStorage(bits, size, data);
    }
}
