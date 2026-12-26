package org.kylebeep.legacyconnector.mixinplugin.late;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/**
 * Applies the given configs to the game's {@code ItemStack} with the real Mixin and {@code LegacyMixinPlugin}, in a JVM of its own, writes the class to the first
 * argument and prints whether {@link LegacyHookTargets} knows a hook on the put-back constructor. The class is not defined by then: no stack was read.
 */
public final class StackLoadedRun {
    private static final String TARGET = "net.minecraft.world.item.ItemStack";

    private StackLoadedRun() {}

    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Method go = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        go.setAccessible(true);
        go.invoke(null, MixinEnvironment.Phase.INIT);
        go.invoke(null, MixinEnvironment.Phase.DEFAULT);
        for (int i = 1; i < args.length; i++) Mixins.addConfiguration(args[i]);
        try (InputStream in = StackLoadedRun.class.getClassLoader().getResourceAsStream(TARGET.replace('.', '/') + ".class")) {
            Files.write(Path.of(args[0]), FixtureMixinService.factory().createTransformer().transformClassBytes(TARGET, TARGET, in.readAllBytes()));
        }
        System.out.println("hooked=" + LegacyHookTargets.hooked(TARGET.replace('.', '/'), "lc$loaded", "(Lnet/minecraft/nbt/CompoundTag;)V"));
    }
}
