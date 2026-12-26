package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Vertex memory the layer allocates for a legacy mod's builder or buffer source, freed when nothing refers to it any more. The game's own buffers live as long
 * as the game or are closed by their owner; a legacy mod does neither: {@code MultiBufferSource.immediate(Tesselator.getInstance().getBuilder())} in a
 * render method makes a source every frame (it cost nothing, the tesselator's memory was used), and until 1.16.5 a builder's memory was a direct
 * {@code ByteBuffer} the garbage collector freed. The memory is outside the heap, so each one was lost for good.
 *
 * <p>A finalizer on the buffer itself and not a cleaner on the source or the builder: a consumer, a started builder and a finished mesh all refer to the buffer
 * and may outlive the object the mod made it with.
 *
 * <p>A {@code java.nio.ByteBuffer} over the memory does not refer to the buffer, and a mod may keep just that (or its address). Once one was handed to mod
 * code ({@link #lend}), the finalizer leaves the memory alone: it is lost then, as all of it was before, but never freed under a reader.
 */
public final class CollectedBuffer extends ByteBufferBuilder {
    private volatile boolean lent;

    CollectedBuffer(int capacity) {
        super(capacity);
    }

    /** Before a slice of the mesh's memory (vertices or indices) goes to mod code: buffers of this class under it are no longer freed by themselves. */
    public static void lend(MeshData mesh) {
        try {
            for (Field part : Parts.OF_MESH) {
                Object result = part.get(mesh);
                if (result != null && Parts.OWNER.get(result) instanceof CollectedBuffer buffer) buffer.lent = true;
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The way from a mesh to its buffers: its two results and the builder each result belongs to (found by type; the last is the inner class's outer object). */
    private static final class Parts {
        static final List<Field> OF_MESH = fields(MeshData.class, ByteBufferBuilder.Result.class);
        static final Field OWNER = fields(ByteBufferBuilder.Result.class, ByteBufferBuilder.class).get(0);

        private static List<Field> fields(Class<?> owner, Class<?> type) {
            List<Field> out = new ArrayList<>();
            for (Field f : owner.getDeclaredFields()) {
                if (f.getType() != type) continue;
                f.setAccessible(true);
                out.add(f);
            }
            if (out.isEmpty()) throw new IllegalStateException(owner.getName() + " has no field of " + type.getName());
            return out;
        }
    }

    /** Closing twice does nothing: a buffer its owner closed is left alone, and so is one a mod may hold a slice of. */
    @Override
    @SuppressWarnings({"deprecation", "removal"})
    protected void finalize() {
        if (!lent) close();
    }
}
