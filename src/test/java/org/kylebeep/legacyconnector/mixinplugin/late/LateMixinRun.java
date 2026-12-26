package org.kylebeep.legacyconnector.mixinplugin.late;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;

/**
 * Runs the real Mixin and MixinExtras with {@code LegacyMixinPlugin} on the fixture target, in a JVM of its own (Mixin's state is global).
 * Arguments: the file for the transformed class, then the configs in registration order. Prints {@code order=} (the extensions' postApply
 * order) and {@code log=} (what the transformed class did).
 */
public final class LateMixinRun {
    private static final String TARGET = "legacyconnector.v1_12_2.latefixture.LateTarget";

    private LateMixinRun() {}

    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Method go = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        go.setAccessible(true);
        go.invoke(null, MixinEnvironment.Phase.INIT);
        go.invoke(null, MixinEnvironment.Phase.DEFAULT);
        for (int i = 1; i < args.length; i++) Mixins.addConfiguration(args[i]);
        IMixinTransformer transformer = FixtureMixinService.factory().createTransformer();
        byte[] out;
        try (InputStream in = LateMixinRun.class.getClassLoader().getResourceAsStream(TARGET.replace('.', '/') + ".class")) {
            out = transformer.transformClassBytes(TARGET, TARGET, in.readAllBytes());
        }
        Files.write(Path.of(args[0]), out);
        StringBuilder order = new StringBuilder();
        for (IExtension e : transformer.getExtensions().getActiveExtensions()) order.append(e.getClass().getName()).append(' ');
        System.out.println("order=" + order);

        ClassLoader game = new ClassLoader(LateMixinRun.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (!name.equals(TARGET)) return super.loadClass(name, resolve);
                Class<?> c = findLoadedClass(name);
                return c != null ? c : defineClass(name, out, 0, out.length);
            }

            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] made = transformer.generateClass(MixinEnvironment.getCurrentEnvironment(), name);
                if (made == null) throw new ClassNotFoundException(name);
                return defineClass(name, made, 0, made.length);
            }
        };
        Class<?> target = Class.forName(TARGET, true, game);
        target.getMethod("shoot", Object.class, float.class).invoke(target.getConstructor().newInstance(), "skeleton", 2.0F);
        System.out.println("log=" + target.getField("LOG").get(null));
    }
}
