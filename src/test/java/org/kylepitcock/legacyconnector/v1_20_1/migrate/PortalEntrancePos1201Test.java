package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * 1.20.1's {@code Entity.portalEntrancePos} was a plain field: a value written on an entity in no portal (a probe entity handed to a teleporter) is
 * read back; an entity inside a portal answers its 1.21.1 portal process's entry.
 */
class PortalEntrancePos1201Test {
    @Test
    void aWriteWithoutAPortalIsReadBack() {
        Object probe = new Object();
        assertNull(Round6Compat.entrance(null, probe));
        Round6Compat.written(probe, new BlockPos(4, 150, 1));
        assertEquals(new BlockPos(4, 150, 1), Round6Compat.entrance(null, probe));
        Round6Compat.written(probe, null);
        assertNull(Round6Compat.entrance(null, probe));
    }

    @Test
    void theLivePortalProcessWins() {
        Object entity = new Object();
        Round6Compat.written(entity, new BlockPos(1, 2, 3));
        assertEquals(new BlockPos(7, 8, 9), Round6Compat.entrance(new BlockPos(7, 8, 9), entity));
    }

    @Test
    void entitiesKeepTheirOwnValue() {
        Object a = new Object(), b = new Object();
        Round6Compat.written(a, new BlockPos(1, 0, 0));
        assertNull(Round6Compat.entrance(null, b));
    }
}
