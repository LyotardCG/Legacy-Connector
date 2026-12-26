package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import legacyconnector.v1_12_2.org.lwjgl.input.Mouse;
import legacyconnector.v1_12_2.org.lwjgl.util.WaveData;
import legacyconnector.v1_12_2.paulscode.sound.codecs.CodecJOrbis;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.glsl.LegacyFixedState;

/** What 1.12.2's client brought along besides the game: LWJGL 2 and paulscode. */
class ClientLibraries1122Test {
    @TempDir
    Path folder;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static byte[] wav(int bits, int channels, byte... samples) throws Exception {
        var format = new AudioFormat(22050, bits, channels, bits == 16, false);
        var out = new ByteArrayOutputStream();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(samples), format, samples.length / format.getFrameSize()), AudioFileFormat.Type.WAVE, out);
        return out.toByteArray();
    }

    @Test
    void readsWavFiles() throws Exception {
        WaveData mono = WaveData.create(wav(16, 1, (byte) 0x34, (byte) 0x12, (byte) 0xFF, (byte) 0xFF));
        assertEquals(4353, mono.format);
        assertEquals(22050, mono.samplerate);
        assertEquals(4, mono.data.remaining());
        assertEquals(0x1234, mono.data.getShort(0));
        assertEquals(-1, mono.data.getShort(2));
        WaveData stereo = WaveData.create(new ByteArrayInputStream(wav(8, 2, (byte) 1, (byte) 2)));
        assertEquals(4354, stereo.format);
        assertEquals(2, stereo.data.get(1));
        stereo.data.get();
        stereo.dispose();
        assertEquals(0, stereo.data.position());
        assertNull(WaveData.create(new byte[] {1, 2, 3}));
        assertNull(WaveData.create(folder.resolve("missing.wav").toUri().toURL()));
    }

    @Test
    void aCodecSaysWhenAFileIsNoOgg() throws Exception {
        Path file = Files.write(folder.resolve("no.ogg"), new byte[200]);
        var codec = new CodecJOrbis();
        codec.reverseByteOrder(true);
        assertFalse(codec.initialize(file.toUri().toURL()));
        codec.cleanup();
    }

    @Test
    void theMouseFlagIsRemembered() {
        assertTrue(Mouse.isClipMouseCoordinatesToWindow());
        Mouse.setClipMouseCoordinatesToWindow(false);
        assertFalse(Mouse.isClipMouseCoordinatesToWindow());
        Mouse.setClipMouseCoordinatesToWindow(true);
    }

    @Test
    void lightsAreReadBack() {
        var state = LegacyFixedState.current();
        assertArrayEquals(new float[] {0, 0, 0, 1}, state.light(0x4007, 0x1200)); // GL's start values of a light
        assertArrayEquals(new float[] {180}, state.light(0x4007, 0x1206));
        assertEquals(0, state.light(0x4008, 0x1200).length); // no ninth light
    }
}
