package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryUtil;

/** A legacy type's mesh in the format of the shader its setup bound (FormatBridge): IE's block-format layers under the entity shader. */
class FormatBridgeTest {
    @Test
    void blockVerticesBecomeEntityVerticesWithGlDefaults() {
        VertexFormat from = DefaultVertexFormat.BLOCK, to = DefaultVertexFormat.NEW_ENTITY;
        ByteBuffer src = MemoryUtil.memAlloc(from.getVertexSize()), dst = MemoryUtil.memAlloc(to.getVertexSize());
        try {
            int pos = from.getOffset(VertexFormatElement.POSITION), col = from.getOffset(VertexFormatElement.COLOR);
            int uv = from.getOffset(VertexFormatElement.UV0), light = from.getOffset(VertexFormatElement.UV2), normal = from.getOffset(VertexFormatElement.NORMAL);
            src.putFloat(pos, 1F).putFloat(pos + 4, 2F).putFloat(pos + 8, 3F);
            src.putInt(col, 0xF217A1EF);
            src.putFloat(uv, 0.25F).putFloat(uv + 4, 0.75F);
            src.putInt(light, 0x00A00050);
            src.put(normal, (byte) 0).put(normal + 1, (byte) 0).put(normal + 2, (byte) 127);

            FormatBridge.copyVertex(MemoryUtil.memAddress(src), from, MemoryUtil.memAddress(dst), to);

            assertEquals(3F, dst.getFloat(to.getOffset(VertexFormatElement.POSITION) + 8));
            assertEquals(0xF217A1EF, dst.getInt(to.getOffset(VertexFormatElement.COLOR)));
            assertEquals(0.75F, dst.getFloat(to.getOffset(VertexFormatElement.UV0) + 4));
            // the lightmap coordinates stay lightmap coordinates; the overlay a block mesh does not have is "no overlay"
            assertEquals(0x00A00050, dst.getInt(to.getOffset(VertexFormatElement.UV2)));
            assertEquals(FormatBridge.NO_OVERLAY, dst.getInt(to.getOffset(VertexFormatElement.UV1)));
            assertEquals(127, dst.get(to.getOffset(VertexFormatElement.NORMAL) + 2));
        } finally {
            MemoryUtil.memFree(src);
            MemoryUtil.memFree(dst);
        }
    }

    @Test
    void missingElementsTakeGlDefaults() {
        VertexFormat from = DefaultVertexFormat.POSITION, to = DefaultVertexFormat.NEW_ENTITY;
        ByteBuffer src = MemoryUtil.memAlloc(from.getVertexSize()), dst = MemoryUtil.memAlloc(to.getVertexSize());
        try {
            src.putFloat(0, 5F).putFloat(4, 6F).putFloat(8, 7F);
            FormatBridge.copyVertex(MemoryUtil.memAddress(src), from, MemoryUtil.memAddress(dst), to);
            assertEquals(0xFFFFFFFF, dst.getInt(to.getOffset(VertexFormatElement.COLOR)));
            assertEquals(FormatBridge.FULL_BRIGHT, dst.getInt(to.getOffset(VertexFormatElement.UV2)));
            assertEquals(127, dst.get(to.getOffset(VertexFormatElement.NORMAL) + 1));
            assertEquals(0F, dst.getFloat(to.getOffset(VertexFormatElement.UV0)));
        } finally {
            MemoryUtil.memFree(src);
            MemoryUtil.memFree(dst);
        }
    }

    @Test
    void convertsOnlyWhenEveryReadElementIsThereOrDefaulted() {
        org.junit.jupiter.api.Assertions.assertTrue(FormatBridge.convertible(DefaultVertexFormat.BLOCK, DefaultVertexFormat.NEW_ENTITY));
        org.junit.jupiter.api.Assertions.assertTrue(FormatBridge.carries(DefaultVertexFormat.NEW_ENTITY, DefaultVertexFormat.BLOCK));
        org.junit.jupiter.api.Assertions.assertFalse(FormatBridge.carries(DefaultVertexFormat.POSITION_COLOR, DefaultVertexFormat.BLOCK));
        // a format with an element nothing defaults (a pack's own attribute the mesh lacks) is left alone
        VertexFormatElement own = VertexFormatElement.register(31, 0, VertexFormatElement.Type.FLOAT, VertexFormatElement.Usage.GENERIC, 2);
        VertexFormat extended = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("Extra", own).build();
        org.junit.jupiter.api.Assertions.assertFalse(FormatBridge.convertible(DefaultVertexFormat.BLOCK, extended));
        // such a format (Iris's ENTITY: NEW_ENTITY + its own) is built from the vanilla format it extends; a vanilla one has none
        VertexFormat entity = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("Color", VertexFormatElement.COLOR)
                .add("UV0", VertexFormatElement.UV0).add("UV1", VertexFormatElement.UV1).add("UV2", VertexFormatElement.UV2)
                .add("Normal", VertexFormatElement.NORMAL).padding(1).add("Extra", own).build();
        assertEquals(DefaultVertexFormat.NEW_ENTITY, FormatBridge.vanillaBase(entity));
        org.junit.jupiter.api.Assertions.assertTrue(FormatBridge.convertible(DefaultVertexFormat.BLOCK, FormatBridge.vanillaBase(entity)));
        org.junit.jupiter.api.Assertions.assertNull(FormatBridge.vanillaBase(DefaultVertexFormat.NEW_ENTITY));
        assertEquals(DefaultVertexFormat.POSITION, FormatBridge.vanillaBase(extended)); // kept only if the pack extends that draw into this format
    }
}
