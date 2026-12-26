package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Forge 25's {@code FMLPlayMessages.OpenContainer}: what a mod's {@code GUIFACTORY} is given to make the screen of a container the server opened. */
public final class OpenContainer1132 {
    private final ResourceLocation id;
    private final int windowId;
    private final FriendlyByteBuf additionalData;

    public OpenContainer1132(ResourceLocation id, int windowId, FriendlyByteBuf additionalData) {
        this.id = id;
        this.windowId = windowId;
        this.additionalData = additionalData;
    }

    public ResourceLocation getId() {
        return id;
    }

    public int getWindowId() {
        return windowId;
    }

    public FriendlyByteBuf getAdditionalData() {
        return additionalData;
    }
}
