package org.kylebeep.legacyconnector.forge;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Starts MixinExtras (@WrapOperation, @WrapMethod, @Local) before the layer's mixins are applied; Forge 1.20.1 does not do it. */
public final class MixinExtrasPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String mixinPackage) { com.llamalad7.mixinextras.MixinExtrasBootstrap.init(); }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
