package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.ticks.TickPriority;
import org.junit.jupiter.api.Test;

/** 1.16's tickNextTickSet / tickNextTickList: a sorted copy of the level's ticks whose edits are written to the level. */
class ScheduledTicks1171Test {
    private static final Object WATER = new Object();

    private static TickNextTickData1171<Object> tick(int x, long due) {
        return new TickNextTickData1171<>(new BlockPos(x, 64, 0), WATER, due, TickPriority.NORMAL);
    }

    @Test
    void editsReachTheLevel() {
        List<TickNextTickData1171<?>> scheduled = new ArrayList<>();
        List<TickNextTickData1171<?>> unscheduled = new ArrayList<>();
        ServerTickList1171.Scheduled<Object> set = new ServerTickList1171.Scheduled<>(scheduled::add, d -> unscheduled.add(d));
        TickNextTickData1171<Object> late = tick(1, 20), early = tick(2, 5), mid = tick(3, 10);
        set.fill(late);
        set.fill(early);
        set.fill(mid);
        assertEquals(List.of(early, mid, late), List.copyOf(set), "sorted by due time, as 1.16's tickNextTickList");
        assertTrue(scheduled.isEmpty(), "the copy itself schedules nothing");

        // the way a mod takes one tick out: find it by position, remove it from both sets
        TickNextTickData1171<Object> found = null;
        for (TickNextTickData1171<Object> d : set) if (d.pos.equals(new BlockPos(3, 64, 0))) found = d;
        assertTrue(set.remove(found));
        assertEquals(List.of(mid), unscheduled);

        var it = set.iterator();
        it.next();
        it.remove();
        assertEquals(List.of(mid, early), unscheduled);

        TickNextTickData1171<Object> added = tick(4, 30);
        set.add(added);
        assertEquals(List.of(added), scheduled);

        set.clear();
        assertEquals(List.of(mid, early, late, added), unscheduled);
    }
}
