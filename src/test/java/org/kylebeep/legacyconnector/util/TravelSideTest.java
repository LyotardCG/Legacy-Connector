package org.kylebeep.legacyconnector.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodType;
import org.junit.jupiter.api.Test;

/** An entity that answers isControlledByLocalInstance itself is still moved by the server when its mod is older than 1.19.4 (#659). */
class TravelSideTest {
    @Test
    void theVersionsWhoseServerAlwaysMovedTheEntity() {
        for (String v : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19", "1.19.2"}) assertTrue(TravelSide.serverAlwaysMoved(v), v);
        for (String v : new String[] {"", "1.19.4", "1.20.1", "1.12.2", "1.7.10", "b1.7.3", "x"}) assertFalse(TravelSide.serverAlwaysMoved(v), v);
    }

    static class Base {
        public boolean steered() {
            return true;
        }
    }

    static class Own extends Base {
        @Override
        public boolean steered() {
            return false;
        }
    }

    static class Below extends Own {}

    @Test
    void theClassThatAnswersIsFound() {
        MethodType desc = MethodType.methodType(boolean.class);
        assertEquals(Base.class, OwnMethods.find(Base.class, "steered", desc).declaredBy());
        assertEquals(Own.class, OwnMethods.find(Below.class, "steered", desc).declaredBy());
        assertNull(OwnMethods.find(Below.class, "absent", desc));
    }
}
