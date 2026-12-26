package legacyconnector.v1_7_10.org.lwjgl.util;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.lwjgl.openal.AL10;

/** LWJGL 2's reader of WAV files into what {@code alBufferData} takes: the samples in the machine's byte order, the OpenAL format and the rate. */
public class WaveData {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Sound");

    public final ByteBuffer data;
    public final int format;
    public final int samplerate;

    private WaveData(ByteBuffer data, int format, int samplerate) {
        this.data = data;
        this.format = format;
        this.samplerate = samplerate;
    }

    protected WaveData(WaveData same) {
        this(same.data, same.format, same.samplerate);
    }

    /** Only resets the buffer (it is freed with the object, as LWJGL 2 left it). */
    public void dispose() {
        data.clear();
    }

    private interface Source {
        AudioInputStream open() throws Exception;
    }

    /** LWJGL 2 answered null for whatever could not be read. */
    private static WaveData read(String what, Source source) {
        try {
            return create(source.open());
        } catch (Exception e) {
            LOG.debug("Unable to create from {}, {}", what, e.getMessage());
            return null;
        }
    }

    public static WaveData create(URL path) {
        return read("url", () -> AudioSystem.getAudioInputStream(new BufferedInputStream(path.openStream())));
    }

    public static WaveData create(String path) {
        return create(Thread.currentThread().getContextClassLoader().getResource(path));
    }

    public static WaveData create(InputStream is) {
        return read("inputstream", () -> AudioSystem.getAudioInputStream(is));
    }

    public static WaveData create(byte[] buffer) {
        return read("byte array", () -> AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(buffer))));
    }

    public static WaveData create(ByteBuffer buffer) {
        return read("ByteBuffer", () -> {
            byte[] bytes;
            if (buffer.hasArray()) {
                bytes = buffer.array();
            } else {
                bytes = new byte[buffer.capacity()];
                buffer.get(bytes);
            }
            return AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(bytes)));
        });
    }

    public static WaveData create(AudioInputStream ais) {
        AudioFormat from = ais.getFormat();
        int bits = from.getSampleSizeInBits();
        int format = switch (from.getChannels()) {
            case 1 -> bits == 8 ? AL10.AL_FORMAT_MONO8 : bits == 16 ? AL10.AL_FORMAT_MONO16 : 0;
            case 2 -> bits == 8 ? AL10.AL_FORMAT_STEREO8 : bits == 16 ? AL10.AL_FORMAT_STEREO16 : 0;
            default -> 0; // OpenAL has no such format: alBufferData answers with an error, as it did
        };
        byte[] bytes;
        try (ais) {
            // the whole file: LWJGL 2 read what the stream called available, which for some streams is only a part
            bytes = ais.readAllBytes();
        } catch (IOException e) {
            return null;
        }
        ByteBuffer data = ByteBuffer.allocateDirect(bytes.length).order(ByteOrder.nativeOrder());
        if (bits == 16) {
            data.asShortBuffer().put(ByteBuffer.wrap(bytes).order(from.isBigEndian() ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN).asShortBuffer());
        } else {
            data.put(bytes).rewind();
        }
        return new WaveData(data, format, (int) from.getSampleRate());
    }
}
