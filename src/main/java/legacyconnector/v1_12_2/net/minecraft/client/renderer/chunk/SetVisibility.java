package legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk;

import java.util.BitSet;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;

/** Which faces of a chunk section see each other through it ({@link VisGraph} works it out). */
public class SetVisibility {
    private static final int COUNT_FACES = 6;
    private final BitSet bitSet = new BitSet(COUNT_FACES * COUNT_FACES);

    /** Every face of the set sees every other one of it, and itself. */
    public void setManyVisible(Set<EnumFacing> faces) {
        for (EnumFacing a : faces) {
            for (EnumFacing b : faces) setVisible(a, b, true);
        }
    }

    public void setVisible(EnumFacing a, EnumFacing b, boolean visible) {
        bitSet.set(a.ordinal() + b.ordinal() * COUNT_FACES, visible);
        bitSet.set(b.ordinal() + a.ordinal() * COUNT_FACES, visible);
    }

    public void setAllVisible(boolean visible) {
        bitSet.set(0, COUNT_FACES * COUNT_FACES, visible);
    }

    public boolean isVisible(EnumFacing a, EnumFacing b) {
        return bitSet.get(a.ordinal() + b.ordinal() * COUNT_FACES);
    }

    /** The table of faces (a debug text). */
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder(" ");
        for (EnumFacing face : EnumFacing.values()) out.append(' ').append(letter(face));
        out.append('\n');
        for (EnumFacing a : EnumFacing.values()) {
            out.append(letter(a));
            for (EnumFacing b : EnumFacing.values()) out.append(' ').append(a == b ? ' ' : isVisible(a, b) ? 'Y' : 'n');
            out.append('\n');
        }
        return out.toString();
    }

    private static char letter(EnumFacing face) {
        return face.toString().toUpperCase(java.util.Locale.ROOT).charAt(0);
    }
}
