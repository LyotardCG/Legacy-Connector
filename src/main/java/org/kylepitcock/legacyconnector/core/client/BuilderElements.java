package org.kylepitcock.legacyconnector.core.client;

/** The game's vertex builder seen by the layer ({@code BufferBuilderMiscElementMixin}): which elements the open vertex still lacks. */
public interface BuilderElements {
    /** A mask of element ids ({@code VertexFormatElement.mask()}); 0 when no vertex is open or it has every element of the format. */
    int legacyconnector$elementsToFill();
}
