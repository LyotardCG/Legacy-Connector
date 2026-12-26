package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.entity.Pose;
import org.junit.jupiter.api.Test;

/** A pose a 1.18.2 mod brings back does not take the name of the game's own one. */
class EnumConstants1201Test {
    @Test
    void theGamesNamesStayItsOwn() {
        assertEquals("DIGGING$21", EnumConstants1201.free(Pose.class, "DIGGING", 21));
        assertEquals("GLIDING_BACKWARDS", EnumConstants1201.free(Pose.class, "GLIDING_BACKWARDS", 21));
    }
}
