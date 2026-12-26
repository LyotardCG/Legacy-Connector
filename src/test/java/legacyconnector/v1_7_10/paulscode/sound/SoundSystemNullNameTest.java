package legacyconnector.v1_7_10.paulscode.sound;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** A sound whose file is missing has no source name; mods hand that null back to every call (IC2's audio cleanup, #324). */
class SoundSystemNullNameTest {
    @Test
    void aSourceWithoutANameIsNoSource() {
        SoundSystem sounds = new SoundSystem();
        String name = sounds.quickPlay(false, "no/such/file.ogg", false, 0, 0, 0, 0, 0);
        assertNull(name);
        assertDoesNotThrow(() -> {
            sounds.play(name);
            sounds.setVolume(name, 0.5F);
            sounds.setPosition(name, 1, 2, 3);
            sounds.stop(name);
            sounds.removeSource(name);
        });
        assertFalse(sounds.playing(name));
    }
}
