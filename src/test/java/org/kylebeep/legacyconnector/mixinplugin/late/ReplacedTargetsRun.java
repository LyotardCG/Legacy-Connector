package org.kylebeep.legacyconnector.mixinplugin.late;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

/**
 * Runs the real Mixin and MixinExtras on the classes of {@code replaced.Targets}, in a JVM of its own. Arguments: the folder of the made classes, then the
 * configs. Prints per class the value and the hooks that ran, or why Mixin gave up.
 */
public final class ReplacedTargetsRun {
    private static final String TARGETS = "org.kylebeep.legacyconnector.mixinplugin.late.replaced.Targets$";

    private ReplacedTargetsRun() {}

    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Method go = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        go.setAccessible(true);
        go.invoke(null, MixinEnvironment.Phase.INIT);
        go.invoke(null, MixinEnvironment.Phase.DEFAULT);
        for (int i = 1; i < args.length; i++) Mixins.addConfiguration(args[i]);
        IMixinTransformer transformer = FixtureMixinService.factory().createTransformer();
        for (String simple : new String[] {"Same", "Higher", "Broken", "After"}) {
            String name = TARGETS + simple;
            byte[] made;
            try (InputStream in = ReplacedTargetsRun.class.getClassLoader().getResourceAsStream(name.replace('.', '/') + ".class")) {
                made = transformer.transformClassBytes(name, name, in.readAllBytes());
            } catch (Throwable t) {
                Throwable cause = t;
                while (cause.getCause() != null) cause = cause.getCause();
                System.out.println(simple + ": " + t.getClass().getSimpleName() + " / " + cause.getClass().getSimpleName());
                continue;
            }
            Files.write(Path.of(args[0]).resolveSibling(simple + ".class"), made);
            Class<?> c = new ClassLoader(ReplacedTargetsRun.class.getClassLoader()) {
                Class<?> make() {
                    return defineClass(name, made, 0, made.length);
                }

                @Override
                protected Class<?> findClass(String other) throws ClassNotFoundException {
                    byte[] b = transformer.generateClass(MixinEnvironment.getCurrentEnvironment(), other);
                    if (b == null) throw new ClassNotFoundException(other);
                    return defineClass(other, b, 0, b.length);
                }
            }.make();
            Object target = c.getConstructor().newInstance();
            Object value = c.getMethod("absorb", int.class).invoke(target, 5);
            System.out.println(simple + ": " + value + " " + c.getField("log").get(target));
        }
    }
}
