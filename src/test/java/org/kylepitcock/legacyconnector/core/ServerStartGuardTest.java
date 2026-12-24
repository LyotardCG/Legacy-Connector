package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link ServerStartGuard}: which returns of the dedicated server's {@code main} end the process. */
class ServerStartGuardTest {
    private final List<Integer> exits = new ArrayList<>();
    private IntConsumer saved;

    @BeforeEach
    void capture() {
        ServerStartGuard.reset();
        saved = ServerStartGuard.exit;
        ServerStartGuard.exit = exits::add;
    }

    @AfterEach
    void restore() {
        ServerStartGuard.exit = saved;
        ServerStartGuard.reset();
    }

    @Test
    void eulaNotAcceptedKeepsVanillasReturn() {
        // main logs "You need to agree to the EULA" at INFO and returns: nothing is marked, the JVM ends as vanilla's does (status 0)
        ServerStartGuard.mainReturned();
        assertTrue(exits.isEmpty(), "the EULA return is vanilla's own exit path");
    }

    @Test
    void initSettingsKeepsVanillasReturn() {
        // --initSettings writes server.properties and eula.txt, logs "Initialized" at INFO and returns
        ServerStartGuard.mainReturned();
        assertTrue(exits.isEmpty(), "--initSettings exits as vanilla does");
    }

    @Test
    void dataPacksThatFailEndTheProcessWithStatusOne() {
        ServerStartGuard.failureLogged("the data packs did not load");
        ServerStartGuard.mainReturned();
        assertEquals(List.of(1), exits);
    }

    @Test
    void aStartedServerIsNeverEnded() {
        ServerStartGuard.spinning();
        ServerStartGuard.failureLogged("an exception while the server was created");
        ServerStartGuard.mainReturned();
        assertTrue(exits.isEmpty(), "main returning after spin leaves the server thread running");
    }

    @Test
    void theSwitchTurnsItOff() {
        assertFalse(ServerStartGuard.shouldExit(true, false, false));
        assertTrue(ServerStartGuard.shouldExit(true, false, true));
    }
}
