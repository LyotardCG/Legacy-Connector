package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which stored copy a repeated draw uses, and when it goes back to being written out. */
class KeptDrawTest {
    private final List<String> made = new ArrayList<>(), released = new ArrayList<>();
    private boolean can = true;
    private final KeptDraw.Store<String, String> store = new KeptDraw.Store<>(new KeptDraw.Copies<>() {
        @Override
        public boolean matches(String copy, String state) {
            return copy.equals(state);
        }

        @Override
        public String make(String state) {
            made.add(state);
            return can ? state : null;
        }

        @Override
        public void release(String copy) {
            released.add(copy);
        }
    });

    @Test
    void aBufferDrawnOnceIsNeverCopied() {
        assertNull(store.get("a"));
        assertEquals(List.of(), made);
    }

    @Test
    void oneCopyForEachStateOfAFrame() {
        for (int frame = 0; frame < 100; frame++) {
            store.get("stencil");
            store.get("colour");
        }
        assertEquals(List.of("colour", "stencil"), made);
        assertEquals("stencil", store.get("stencil"));
        store.release();
        assertEquals(List.of("colour", "stencil"), released);
    }

    @Test
    void aStateThatIsNewEveryTimeEndsTheCopies() {
        for (int i = 0; i < 50; i++) store.get("light " + i);
        assertEquals(KeptDraw.MIN_BAKES, made.size());
        assertEquals(made, released);
    }

    @Test
    void theOldestCopyGoesWhenThereAreTooMany() {
        for (int i = 0; i <= KeptDraw.MAX_COPIES; i++) {
            for (int n = 0; n < 20; n++) store.get("s" + i);
        }
        assertEquals(List.of("s0"), released);
        assertNotNull(store.get("s1"));
    }

    @Test
    void dataThatChangesEveryFrameIsNotCopiedEveryFrame() {
        for (int frame = 0; frame < 100; frame++) {
            store.change();
            for (int n = 0; n < 3; n++) store.get("a");
        }
        assertEquals(KeptDraw.MIN_BAKES, made.size());
        assertEquals(made, released);
    }

    @Test
    void dataDrawnOnceBetweenChangesIsNeverCopied() {
        for (int frame = 0; frame < 100; frame++) {
            store.change();
            assertNull(store.get("a"));
        }
        assertEquals(List.of(), made);
    }

    @Test
    void dataThatStopsChangingIsCopiedAgain() {
        dataThatChangesEveryFrameIsNotCopiedEveryFrame();
        store.change();
        for (int n = 0; n < KeptDraw.RETRY; n++) store.get("a");
        assertNotNull(store.get("a"));
        assertEquals(KeptDraw.MIN_BAKES + 1, made.size());
    }

    @Test
    void whatCannotBeCopiedIsTriedOnce() {
        can = false;
        for (int i = 0; i < 10; i++) assertNull(store.get("a"));
        assertEquals(1, made.size());
    }
}
