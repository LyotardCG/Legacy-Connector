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

/** Applies a mod's mixins to the real 1.12.2 enchanting classes in a JVM of its own; writes each class beside the first argument, named by its simple name. */
public final class EnchantingTableRun {
    static final String MC = "legacyconnector.v1_12_2.net.minecraft.";
    static final String CONTAINER = MC + "inventory.ContainerEnchantment";

    private EnchantingTableRun() {}

    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Method go = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        go.setAccessible(true);
        go.invoke(null, MixinEnvironment.Phase.INIT);
        go.invoke(null, MixinEnvironment.Phase.DEFAULT);
        for (int i = 1; i < args.length; i++) Mixins.addConfiguration(args[i]);
        var transformer = FixtureMixinService.factory().createTransformer();
        String owner = CONTAINER.replace('.', '/');
        System.out.println("before=" + LegacyHookTargets.hooksAny(owner, Set.of("<init>")));
        for (String target : new String[] {CONTAINER, MC + "client.gui.GuiEnchantment", MC + "client.gui.inventory.GuiContainer"}) {
            try (InputStream in = EnchantingTableRun.class.getClassLoader().getResourceAsStream(target.replace('.', '/') + ".class")) {
                Files.write(Path.of(args[0]).resolveSibling(target.substring(target.lastIndexOf('.') + 1) + ".class"),
                        transformer.transformClassBytes(target, target, in.readAllBytes()));
            }
        }
        System.out.println("own=" + LegacyHookTargets.hooksAny(owner, Set.of("<init>")) + " data=" + LegacyHookTargets.hooksAny(owner, Set.of("broadcastData"))
                + " other=" + LegacyHookTargets.hooksAny(owner, Set.of("canInteractWith")));
    }
}
