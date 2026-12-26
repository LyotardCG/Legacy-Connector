package org.kylebeep.legacyconnector.mixinplugin.late;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/**
 * Applies a mod's mixin to the real legacy living entity class with the real Mixin and {@code LegacyMixinPlugin}, in a JVM of its own, writes the class
 * to the first argument and prints what {@link LegacyHookTargets} then knows. The other arguments are the configs.
 */
public final class LivingStepsRun {
    static final String TARGET = "legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase";

    private LivingStepsRun() {}

    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Method go = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        go.setAccessible(true);
        go.invoke(null, MixinEnvironment.Phase.INIT);
        go.invoke(null, MixinEnvironment.Phase.DEFAULT);
        for (int i = 1; i < args.length; i++) Mixins.addConfiguration(args[i]);
        try (InputStream in = LivingStepsRun.class.getClassLoader().getResourceAsStream(TARGET.replace('.', '/') + ".class")) {
            Files.write(Path.of(args[0]), FixtureMixinService.factory().createTransformer().transformClassBytes(TARGET, TARGET, in.readAllBytes()));
        }
        String owner = TARGET.replace('.', '/'), source = "(Llegacyconnector/v1_12_2/net/minecraft/util/DamageSource;";
        String mixin = "legacyconnector.v1_12_2.latefixture.steps.LivingStepsMixin";
        System.out.println("walk=" + LegacyHookTargets.hooked(owner, "frostWalk", "(Llegacyconnector/v1_12_2/net/minecraft/util/math/BlockPos;)V")
                + " totem=" + LegacyHookTargets.hooked(owner, "checkTotemDeathProtection", source + ")Z")
                + " armour=" + LegacyHookTargets.hooked(owner, "damageEntity", source + "F)V")
                + " update=" + LegacyHookTargets.hooked(owner, "onLivingUpdate", "()V")
                + " only=" + LegacyHookTargets.hooksOnly(owner, mixin, Set.of("frostWalk", "checkTotemDeathProtection", "damageEntity"))
                + " fewer=" + LegacyHookTargets.hooksOnly(owner, mixin, Set.of("frostWalk")));
    }
}
