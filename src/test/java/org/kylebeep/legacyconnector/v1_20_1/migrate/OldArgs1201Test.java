package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

class OldArgs1201Test {
    private static final class Now extends Args {
        private Now(Object... values) {
            super(values);
        }

        @Override
        public <T> void set(int index, T value) {
            values[index] = value;
        }

        @Override
        public void setAll(Object... all) {
            System.arraycopy(all, 0, values, 0, all.length);
        }
    }

    @Test
    void oldPlacesReadAndWriteTheNewCall() {
        Object[] call = {"solid", 1.0, 2.0, 3.0, "frustum", "projection"};
        Args old = OldArgs1201.of(new Now(call), "0,-1,1,2,3", new Object[] {null, "pose", null, null, null});
        assertEquals(5, old.size());
        assertEquals("pose", old.get(1));
        assertEquals(3.0, (double) old.get(4));
        old.set(0, "translucent");
        old.set(1, "other pose");
        assertEquals("other pose", old.get(1));
        assertArrayEquals(new Object[] {"translucent", 1.0, 2.0, 3.0, "frustum", "projection"}, call);
        old.setAll("cutout", "pose", 7.0, 8.0, 9.0);
        assertArrayEquals(new Object[] {"cutout", 7.0, 8.0, 9.0, "frustum", "projection"}, call);
        assertThrows(IllegalArgumentException.class, () -> old.setAll("cutout"));
    }
}
