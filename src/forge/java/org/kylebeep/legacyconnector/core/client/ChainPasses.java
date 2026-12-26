package org.kylebeep.legacyconnector.core.client;

import java.util.List;
import net.minecraft.client.renderer.PostPass;

/** The passes a post-processing chain runs ({@code mixin/PostChainPassesMixin}). */
public interface ChainPasses {
    List<PostPass> legacyconnector$passes();
}
