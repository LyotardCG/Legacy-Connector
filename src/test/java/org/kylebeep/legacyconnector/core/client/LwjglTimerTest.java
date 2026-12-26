package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** LWJGL 2's {@code Timer}: a screen that slides in and closes when its slide is over needs a time that moves with {@code tick}. */
class LwjglTimerTest {
    @Test
    void time1122MovesWithTheTick() throws InterruptedException {
        var t = new legacyconnector.v1_12_2.org.lwjgl.util.Timer();
        assertEquals(0.0F, t.getTime());
        Thread.sleep(30);
        assertEquals(0.0F, t.getTime(), "the time stands still between two ticks");
        legacyconnector.v1_12_2.org.lwjgl.util.Timer.tick();
        float ran = t.getTime();
        assertTrue(ran >= 0.02F, "ran " + ran);

        t.pause();
        Thread.sleep(20);
        legacyconnector.v1_12_2.org.lwjgl.util.Timer.tick();
        assertTrue(t.isPaused());
        assertEquals(ran, t.getTime(), "a paused timer keeps its time");
        t.resume();
        assertFalse(t.isPaused());
        assertEquals(ran, t.getTime(), 0.0005F, "it goes on from there");

        t.set(0.25F);
        assertEquals(0.25F, t.getTime());
        t.pause();
        assertEquals("Timer[Time=0.25, Paused=true]", t.toString());
        t.reset();
        assertEquals(0.0F, t.getTime());
    }

    @Test
    void time1710MovesWithTheTick() throws InterruptedException {
        var t = new legacyconnector.v1_7_10.org.lwjgl.util.Timer();
        t.set(0.5F);
        Thread.sleep(20);
        assertEquals(0.5F, t.getTime());
        legacyconnector.v1_7_10.org.lwjgl.util.Timer.tick();
        assertTrue(t.getTime() >= 0.51F, "time " + t.getTime());
    }
}
