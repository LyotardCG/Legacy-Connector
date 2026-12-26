package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.kylebeep.legacyconnector.core.client.BuilderElements;
import org.kylebeep.legacyconnector.core.client.StaleBuilders;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * NeoForge's {@code VertexConsumer.misc(element, rawData)} on the game's builder: the element's raw memory, four bytes per int, as NeoForge's quad
 * baker takes it, written into the vertex's slot for that element (vanilla's builder kept the default, which drops it, so a format with an element
 * of its own, such as a second float texture coordinate set, could not be filled and the vertex failed with "Missing elements"). An element the
 * vertex has already had, or one its format lacks, is ignored as {@code setUv} and the other setters ignore it. Also answers which elements the
 * open vertex still lacks ({@link BuilderElements}), the element index of a 1.16 builder that a mod's raw writes continue from. A builder the buffer
 * source already ended forwards the write to its live successor ({@link StaleBuilders}).
 */
@Mixin(BufferBuilder.class)
public abstract class BufferBuilderMiscElementMixin implements VertexConsumer, BuilderElements {
    @Shadow
    private int elementsToFill;

    @Shadow
    private boolean building;

    @Shadow
    private long vertexPointer;

    @Shadow
    private int vertices;

    @Shadow
    @org.spongepowered.asm.mixin.Final
    private int vertexSize;

    @Shadow
    private long beginElement(VertexFormatElement element) {
        throw new AssertionError();
    }

    @Override
    public VertexConsumer misc(VertexFormatElement element, int... rawData) {
        // a builder the buffer source already ended writes to the one that followed it, as the other writes do (BufferBuilderStaleForwardMixin)
        BufferBuilder self = (BufferBuilder) (Object) this;
        BufferBuilder to = StaleBuilders.target(self, b -> (BufferBuilder) ((StaleBuilders.Link) b).legacyconnector$successor(),
                b -> ((BufferBuilderMiscElementMixin) (Object) b).building);
        if (to != self) return to.misc(element, rawData);
        long at = beginElement(element);
        if (at == -1L) return this;
        int bytes = Math.min(element.byteSize(), rawData.length * 4);
        for (int i = 0; i < bytes; i++) MemoryUtil.memPutByte(at + i, (byte) (rawData[i >> 2] >>> ((i & 3) * 8)));
        return this;
    }

    @Override
    public int legacyconnector$elementsToFill() {
        return elementsToFill;
    }

    @Override
    public long legacyconnector$vertexFromEnd(int fromEnd) {
        if (!building || vertexPointer == -1L || fromEnd < 1 || fromEnd > vertices) return 0L;
        return vertexPointer - (long) (fromEnd - 1) * vertexSize;
    }

}
