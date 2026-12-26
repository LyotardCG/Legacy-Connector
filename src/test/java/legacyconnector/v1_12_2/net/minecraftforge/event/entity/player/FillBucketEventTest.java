package legacyconnector.v1_12_2.net.minecraftforge.event.entity.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which listeners hear of a bucket that is aimed at nothing. */
class FillBucketEventTest {
    @Test
    void mods189NeverSawOneWithoutATarget() {
        assertFalse(FillBucketEvent.mcc$sentWithoutTarget("1.8"));
        assertFalse(FillBucketEvent.mcc$sentWithoutTarget("1.8.8"));
        assertFalse(FillBucketEvent.mcc$sentWithoutTarget("1.8.9"));
    }

    @Test
    void laterOnesDo() {
        for (String v : new String[] {"", "1.9.4", "1.10.2", "1.11.2", "1.12.2"}) assertTrue(FillBucketEvent.mcc$sentWithoutTarget(v), v);
    }
}
