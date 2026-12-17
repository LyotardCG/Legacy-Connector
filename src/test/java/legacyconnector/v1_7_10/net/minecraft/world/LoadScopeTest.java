package legacyconnector.v1_7_10.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/**
 * Legacy chunk and height reads on the server thread wait for a chunk nobody has loaded only inside one explicit action
 * ({@link World#mcc$loadingReads}: a teleporter, a command, a player's packet). Everything else (ticks, events such as LOTR's
 * chunk-unwatch handler, generation workers) gets the no-wait answer: the empty chunk, sea level.
 */
class LoadScopeTest {
    @Test
    void readsOutsideAnActionNeverWait() {
        assertFalse(World.mcc$inLoadScope());
    }

    @Test
    void anActionMayWaitAndRestoresTheDefault() {
        AtomicBoolean inside = new AtomicBoolean();
        World.mcc$loadingReads(() -> inside.set(World.mcc$inLoadScope()));
        assertTrue(inside.get());
        assertFalse(World.mcc$inLoadScope());
    }

    @Test
    void nestedActionsKeepTheOuterScope() {
        AtomicBoolean afterInner = new AtomicBoolean();
        World.mcc$loadingReads(() -> {
            World.mcc$loadingReads(() -> {});
            afterInner.set(World.mcc$inLoadScope());
        });
        assertTrue(afterInner.get());
        assertFalse(World.mcc$inLoadScope());
    }

    @Test
    void aFailingActionRestoresTheDefault() {
        assertThrows(IllegalStateException.class, () -> World.mcc$loadingReads(() -> {
            throw new IllegalStateException("handler failed");
        }));
        assertFalse(World.mcc$inLoadScope());
    }

    @Test
    void otherThreadsNeverInheritTheScope() throws InterruptedException {
        AtomicBoolean worker = new AtomicBoolean(true);
        World.mcc$loadingReads(() -> {
            Thread t = new Thread(() -> worker.set(World.mcc$inLoadScope()));
            t.start();
            try {
                t.join();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });
        assertFalse(worker.get());
    }
}
