package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyAnimatedTexture1192Test {
    /** 1.19.2's AnimatedTexture.tick: a frame of n ticks is replaced at the n-th tick, and the last is followed by the first. */
    @Test
    void framesAreShownAsLongAsTheirTime() {
        int[] times = {2, 1, 3};
        int frame = 0, subFrame = 0;
        List<Integer> shown = new ArrayList<>();
        for (int tick = 0; tick < 8; tick++) {
            int[] next = LegacyAnimatedTexture1192.counted(frame, subFrame, times.length, i -> times[i]);
            frame = next[0];
            subFrame = next[1];
            shown.add(frame);
        }
        assertEquals(List.of(0, 1, 2, 2, 2, 0, 0, 1), shown);
    }
}
