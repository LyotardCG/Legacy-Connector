package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import org.kylebeep.legacyconnector.core.client.ChainPasses;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PostChain.class)
public abstract class PostChainPassesMixin implements ChainPasses {
    @Shadow
    @Final
    private List<PostPass> passes;

    @Override
    public List<PostPass> legacyconnector$passes() {
        return passes;
    }
}
