package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WrittenOptionTest {
    private final WrittenOption<Integer> option = new WrittenOption<>();

    @Test
    void aWriteIsReadBackUntilThePlayerChangesTheOption() {
        assertEquals(24, option.read(24));
        option.write(16, 24);
        assertEquals(16, option.read(24));
        assertEquals(16, option.read(24), "reading does not end it");
        assertEquals(20, option.read(20), "the player moved the slider");
        assertEquals(24, option.read(24), "and back: the old write is gone");
    }

    @Test
    void writingWhatTheOptionIsEndsAnEarlierWrite() {
        option.write(16, 24);
        option.write(24, 24);
        assertEquals(24, option.read(24));
    }
}
