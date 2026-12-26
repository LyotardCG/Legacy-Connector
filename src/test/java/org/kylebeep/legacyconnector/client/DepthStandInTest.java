package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** How many full-screen depth copies the handlers of the world's last event cost, and in which order they come. */
class DepthStandInTest {
    private final List<String> log = new ArrayList<>();
    private boolean canKeep = true;
    private final DepthStandIn depth = new DepthStandIn(new DepthStandIn.Copies() {
        @Override
        public boolean keep() {
            log.add("keep");
            return canKeep;
        }

        @Override
        public boolean putIn() {
            log.add("in");
            return true;
        }

        @Override
        public void putBack() {
            log.add("back");
        }
    });

    private void frame(boolean draws) {
        depth.frame(true);
        depth.draw(() -> {
            log.add("handler");
            if (draws) {
                depth.drawing();
                log.add("drawn");
            }
        }, () -> {
            depth.drawing(); // the end of the pass uses the same state; that is no drawing of a handler
            log.add("finish");
        });
    }

    @Test
    void handlersThatDrawNothingCostNoCopy() {
        for (int i = 0; i < 1000; i++) frame(false);
        assertEquals(0, log.stream().filter(s -> s.equals("keep") || s.equals("in") || s.equals("back")).count());
    }

    @Test
    void aDrawingGetsTheDepthFromItsSecondFrameOn() {
        frame(true);
        assertEquals(List.of("handler", "drawn", "finish"), log);
        log.clear();
        frame(true);
        assertEquals(List.of("keep", "handler", "in", "drawn", "finish", "back"), log);
    }

    @Test
    void aPauseKeepsItReadyForAWhile() {
        frame(true);
        for (int i = 0; i < DepthStandIn.KEEP - 2; i++) frame(false);
        log.clear();
        frame(true);
        assertEquals(List.of("keep", "handler", "in", "drawn", "finish", "back"), log);
        for (int i = 0; i < DepthStandIn.KEEP; i++) frame(false);
        log.clear();
        for (int i = 0; i < 50; i++) frame(false);
        assertEquals(0, log.stream().filter(s -> s.equals("keep")).count());
    }

    @Test
    void twoVersionsShareOneKeptDepth() {
        frame(true);
        log.clear();
        depth.frame(true);
        for (int i = 0; i < 2; i++) depth.draw(depth::drawing, () -> {});
        assertEquals(List.of("keep", "in", "back", "in", "back"), log);
    }

    @Test
    void theRealDepthComesBackAfterAFailure() {
        frame(true);
        depth.frame(true);
        log.clear();
        assertThrows(IllegalStateException.class, () -> depth.draw(() -> {
            depth.drawing();
            throw new IllegalStateException();
        }, () -> log.add("finish")));
        assertEquals(List.of("in", "finish", "back"), log);
    }

    @Test
    void nothingIsExchangedWithoutAKeptDepth() {
        frame(true);
        canKeep = false;
        log.clear();
        frame(true);
        assertEquals(List.of("keep", "handler", "drawn", "finish"), log);
    }
}
