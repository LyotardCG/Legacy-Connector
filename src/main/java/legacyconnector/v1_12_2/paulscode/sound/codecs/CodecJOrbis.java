package legacyconnector.v1_12_2.paulscode.sound.codecs;

/** paulscode's Ogg Vorbis codec, for mods that decode files with it themselves: the game's own decoder behind the same calls. */
public class CodecJOrbis extends org.kylebeep.legacyconnector.core.client.LegacyCodecs.Ogg {
    /** The decoded samples are little endian whatever the library asks for; the original had nothing here either. */
    @Override
    public void reverseByteOrder(boolean b) {
    }
}
