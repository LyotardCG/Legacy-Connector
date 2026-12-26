package org.kylebeep.legacyconnector.v1_14_4.client.model;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

/** Forge 28's {@code Attributes}: the format mods passed to {@code IModel.bake}. 1.21.1 bakes every model in the block format. */
public final class Attributes1144 {
    private Attributes1144() {}

    public static final VertexFormat DEFAULT_BAKED_FORMAT = DefaultVertexFormat.BLOCK;

    /** Whether quads in {@code second} hold everything {@code first} asks for. */
    public static boolean moreSpecific(VertexFormat first, VertexFormat second) {
        return second.getElements().containsAll(first.getElements());
    }
}
