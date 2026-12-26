package legacyconnector.v1_12_2.org.lwjgl.util;

import java.io.InputStream;
import java.net.URL;
import java.nio.ByteBuffer;
import javax.sound.sampled.AudioInputStream;

/** LWJGL 2's reader of WAV files for 1.12.2 mods (the 1.7.10 shim's, which does the reading). */
public class WaveData extends legacyconnector.v1_7_10.org.lwjgl.util.WaveData {
    private WaveData(legacyconnector.v1_7_10.org.lwjgl.util.WaveData same) {
        super(same);
    }

    private static WaveData of(legacyconnector.v1_7_10.org.lwjgl.util.WaveData read) {
        return read == null ? null : new WaveData(read);
    }

    public static WaveData create(URL path) {
        return of(legacyconnector.v1_7_10.org.lwjgl.util.WaveData.create(path));
    }

    public static WaveData create(String path) {
        return of(legacyconnector.v1_7_10.org.lwjgl.util.WaveData.create(path));
    }

    public static WaveData create(InputStream is) {
        return of(legacyconnector.v1_7_10.org.lwjgl.util.WaveData.create(is));
    }

    public static WaveData create(byte[] buffer) {
        return of(legacyconnector.v1_7_10.org.lwjgl.util.WaveData.create(buffer));
    }

    public static WaveData create(ByteBuffer buffer) {
        return of(legacyconnector.v1_7_10.org.lwjgl.util.WaveData.create(buffer));
    }

    public static WaveData create(AudioInputStream ais) {
        return of(legacyconnector.v1_7_10.org.lwjgl.util.WaveData.create(ais));
    }
}
