package legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.EnumSet;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;

/** The opaque blocks of a 16x16x16 section, and which of its faces are joined through the others. */
public class VisGraph {
    private static final int SIZE = 4096;
    /** Opaque cells, and the ones a search has been to: a second question starts from what the first one left, as in 1.12. */
    private final BitSet closed = new BitSet(SIZE);
    private int empty = SIZE;

    public void setOpaqueCube(BlockPos pos) {
        closed.set(index(pos), true);
        empty--;
    }

    private static int index(BlockPos pos) {
        return pos.getX() & 15 | (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4;
    }

    /** Fewer than 256 opaque blocks: every face sees every other. */
    public SetVisibility computeVisibility() {
        SetVisibility out = new SetVisibility();
        if (SIZE - empty < 256) {
            out.setAllVisible(true);
        } else if (empty == 0) {
            out.setAllVisible(false);
        } else {
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        if (x != 0 && x != 15 && y != 0 && y != 15 && z != 0 && z != 15) continue;
                        int cell = x | y << 8 | z << 4;
                        if (!closed.get(cell)) out.setManyVisible(flood(cell));
                    }
                }
            }
        }
        return out;
    }

    /** The faces that are reached from a block of the section. */
    public Set<EnumFacing> getVisibleFacings(BlockPos pos) {
        return flood(index(pos));
    }

    private Set<EnumFacing> flood(int start) {
        Set<EnumFacing> faces = EnumSet.noneOf(EnumFacing.class);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        closed.set(start, true);
        while (!queue.isEmpty()) {
            int cell = queue.poll();
            int x = cell & 15, y = cell >> 8 & 15, z = cell >> 4 & 15;
            step(queue, faces, cell - 256, y == 0, EnumFacing.DOWN);
            step(queue, faces, cell + 256, y == 15, EnumFacing.UP);
            step(queue, faces, cell - 16, z == 0, EnumFacing.NORTH);
            step(queue, faces, cell + 16, z == 15, EnumFacing.SOUTH);
            step(queue, faces, cell - 1, x == 0, EnumFacing.WEST);
            step(queue, faces, cell + 1, x == 15, EnumFacing.EAST);
        }
        return faces;
    }

    private void step(ArrayDeque<Integer> queue, Set<EnumFacing> faces, int next, boolean outside, EnumFacing face) {
        if (outside) {
            faces.add(face);
        } else if (!closed.get(next)) {
            closed.set(next, true);
            queue.add(next);
        }
    }
}
