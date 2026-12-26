package org.kylebeep.legacyconnector.mixinplugin.late;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/** Applies a mod's mixins to 1.12.2's enchantment getters and registry in a JVM of its own; writes each class beside the first argument. */
public final class EnchantmentGettersRun {
    private static final String ENCHANTMENT = "legacyconnector.v1_12_2.net.minecraft.enchantment.";

    private EnchantmentGettersRun() {}

    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Method go = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        go.setAccessible(true);
        go.invoke(null, MixinEnvironment.Phase.INIT);
        go.invoke(null, MixinEnvironment.Phase.DEFAULT);
        for (int i = 1; i < args.length; i++) Mixins.addConfiguration(args[i]);
        var transformer = FixtureMixinService.factory().createTransformer();
        for (String target : new String[] {ENCHANTMENT + "EnchantmentHelper", ENCHANTMENT + "EnchantmentProtection",
                "legacyconnector.v1_12_2.net.minecraftforge.registries.ForgeRegistry"}) {
            try (InputStream in = EnchantmentGettersRun.class.getClassLoader().getResourceAsStream(target.replace('.', '/') + ".class")) {
                Files.write(Path.of(args[0]).resolveSibling(target.substring(target.lastIndexOf('.') + 1) + ".class"),
                        transformer.transformClassBytes(target, target, in.readAllBytes()));
            }
        }
        String living = "(Llegacyconnector/v1_12_2/net/minecraft/entity/EntityLivingBase;", owner = ENCHANTMENT.replace('.', '/');
        System.out.println("looting=" + LegacyHookTargets.hooked(owner + "EnchantmentHelper", "getLootingModifier", living + ")I")
                + " knockback=" + LegacyHookTargets.hooked(owner + "EnchantmentHelper", "getKnockbackModifier", living + ")I")
                + " blast=" + LegacyHookTargets.hooked(owner + "EnchantmentProtection", "getBlastDamageReduction", living + "D)D")
                + " burning=" + LegacyHookTargets.hooked(owner + "EnchantmentProtection", "getFireTimeForEntity", living + "I)I"));
    }
}
