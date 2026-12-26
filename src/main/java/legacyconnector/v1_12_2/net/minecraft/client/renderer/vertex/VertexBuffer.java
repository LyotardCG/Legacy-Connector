package legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex;

import java.nio.ByteBuffer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.WorldVertexBufferUploader;
import org.kylebeep.legacyconnector.v1_7_10.client.DisplayLists;
import org.kylebeep.legacyconnector.v1_7_10.client.KeptDraw;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyVertices;

/**
 * 1.12.2 vertex buffer object. The legacy bytes are kept on the heap (a GL buffer would be drawn with the fixed-function client
 * arrays the core profile lacks); the first {@link #drawArrays} decodes them into a draw for the render context, which is kept until the data
 * changes: a mod draws the same buffer every frame, often several times. From the second draw on it comes from the GPU where that gives the same
 * picture ({@link KeptDraw}).
 */
public class VertexBuffer {
    private final VertexFormat vertexFormat;
    private ByteBuffer data;
    private int count;
    /** The decoded data for {@link #decodedMode}, or null. */
    private LegacyVertices.Snapshot decoded;
    private int decodedMode;
    private KeptDraw kept;

    public VertexBuffer(VertexFormat vertexFormatIn) {
        vertexFormat = vertexFormatIn;
    }

    public void bindBuffer() {
    }

    public void bufferData(ByteBuffer data) {
        int size = data.limit() - data.position();
        ByteBuffer copy = ByteBuffer.allocate(size).order(java.nio.ByteOrder.nativeOrder());
        copy.put(data.duplicate());
        copy.flip();
        this.data = copy;
        decoded = null;
        mcc$release();
        count = vertexFormat.getSize() == 0 ? 0 : size / vertexFormat.getSize();
    }

    public void drawArrays(int mode) {
        if (org.kylebeep.legacyconnector.client.renderoracle.RenderTrace.on) org.kylebeep.legacyconnector.client.renderoracle.RenderTrace.op("VB.drawArrays", vertexFormat, data, count, mode);
        if (data == null || count == 0) return;
        LegacyVertices.Snapshot draw = mcc$decoded(mode);
        if (DisplayLists.recording()) {
            if (!DisplayLists.record(() -> LegacyVertices.emit(draw))) LegacyVertices.emit(draw);
            return;
        }
        if (kept == null) kept = new KeptDraw();
        if (!kept.draw(draw)) LegacyVertices.emit(draw);
    }

    /** The buffer's data as a draw of this mode, decoded once per {@link #bufferData}. */
    LegacyVertices.Snapshot mcc$decoded(int mode) {
        if (decoded == null || decodedMode != mode) {
            mcc$release();
            decoded = WorldVertexBufferUploader.decode(new LegacyVertices(), data, vertexFormat, count, mode, false);
            decodedMode = mode;
        }
        return decoded;
    }

    public void unbindBuffer() {
    }

    public void deleteGlBuffers() {
        data = null;
        decoded = null;
        mcc$release();
        kept = null;
        count = 0;
    }

    private void mcc$release() {
        if (kept != null) kept.release();
    }
}
