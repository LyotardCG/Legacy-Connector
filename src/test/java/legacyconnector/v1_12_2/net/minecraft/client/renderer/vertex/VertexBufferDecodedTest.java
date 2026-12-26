package legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.Test;

/** The stored vertices are decoded once per upload and draw mode. */
class VertexBufferDecodedTest {
    private static ByteBuffer triangle(float x) {
        ByteBuffer data = ByteBuffer.allocate(36).order(ByteOrder.nativeOrder());
        for (int i = 0; i < 9; i++) data.putFloat(x + i);
        data.flip();
        return data;
    }

    @Test
    void keepsTheDecodedDrawUntilTheDataChanges() {
        var buffer = new VertexBuffer(DefaultVertexFormats.POSITION);
        buffer.bufferData(triangle(1.0F));
        var first = buffer.mcc$decoded(4);
        assertEquals(3, first.vertices().size());
        assertSame(first, buffer.mcc$decoded(4));
        assertNotSame(first, buffer.mcc$decoded(6));
        buffer.bufferData(triangle(5.0F));
        assertEquals(5.0, buffer.mcc$decoded(4).vertices().get(0)[0]);
    }
}
