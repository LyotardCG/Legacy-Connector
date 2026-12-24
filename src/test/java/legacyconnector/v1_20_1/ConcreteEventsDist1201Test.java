package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A listener on an abstract event gets each concrete subclass ({@link ForgeApi1201#concreteEvents}), found by loading the class files of the event
 * packages. On a dedicated server the client event classes are never loaded: FML's dist cleaner reported an error for each (34 {@code ScreenEvent} lines
 * in a server run with Create and Steam 'n' Rails).
 */
class ConcreteEventsDist1201Test {
    private static final String OWN = "legacyconnector/v1_20_1/net/minecraftforge/event/";

    @Test
    void clientEventsAreNotCandidatesOnADedicatedServer() {
        assertFalse(ForgeApi1201.subclassCandidate("net/neoforged/neoforge/client/event/ScreenEvent$Init$Post.class", OWN, true));
        assertFalse(ForgeApi1201.subclassCandidate("legacyconnector/v1_20_1/net/minecraftforge/client/event/RenderGuiOverlayEvent$Post.class",
                "legacyconnector/v1_20_1/net/minecraftforge/client/event/", true));
        assertTrue(ForgeApi1201.subclassCandidate("net/neoforged/neoforge/event/level/ExplosionEvent$Detonate.class", OWN, true));
        assertTrue(ForgeApi1201.subclassCandidate(OWN + "TickEvent$ServerTickEvent.class", OWN, true));
    }

    @Test
    void theClientKeepsEveryCandidate() {
        assertTrue(ForgeApi1201.subclassCandidate("net/neoforged/neoforge/client/event/ScreenEvent$Init$Post.class", OWN, false));
        assertTrue(ForgeApi1201.subclassCandidate("net/neoforged/neoforge/event/level/ExplosionEvent$Detonate.class", OWN, false));
        assertFalse(ForgeApi1201.subclassCandidate("net/neoforged/neoforge/common/NeoForge.class", OWN, false), "outside the event packages");
        assertFalse(ForgeApi1201.subclassCandidate("net/neoforged/neoforge/event/package-info.txt", OWN, false));
    }
}
