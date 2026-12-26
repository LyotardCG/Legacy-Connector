package org.spongepowered.asm.mixin.extensibility;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;

/**
 * Stand-in for SpongePowered Mixin's class of this name, for the isolated pass that runs legacy coremods when no legacy jar brings a Mixin of its own
 * ({@code LaunchClassLoader.mcc$standIn}). One class is often both the coremod plugin and the config plugin.
 */
public interface IMixinConfigPlugin {
    void onLoad(String mixinPackage);

    String getRefMapperConfig();

    boolean shouldApplyMixin(String targetClassName, String mixinClassName);

    void acceptTargets(Set<String> myTargets, Set<String> otherTargets);

    List<String> getMixins();

    void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo);

    void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo);
}
