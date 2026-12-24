package org.kylepitcock.legacyconnector.testsupport;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Sets FML's distribution before every test class (registered for the whole test JVM through
 * {@code META-INF/services} and {@code junit-platform.properties}). {@code FMLEnvironment.dist} is a constant read from
 * {@code FMLLoader} once, when the class is first used: a test that touched it before any test had set {@code FMLLoader.dist}
 * left it null for the rest of the JVM, and unrelated test classes that ran later failed ("Dist.isClient() ... is null",
 * "Could not initialize class ..."), depending on the order of the run.
 */
public final class FmlDistExtension implements BeforeAllCallback {
    private static volatile boolean done;

    @Override
    public void beforeAll(ExtensionContext context) {
        if (done) return;
        synchronized (FmlDistExtension.class) {
            if (done) return;
            try {
                var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
                dist.setAccessible(true);
                if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
            } catch (ReflectiveOperationException | RuntimeException e) {
                System.err.println("FmlDistExtension: could not set FMLLoader.dist: " + e);
            }
            done = true;
        }
    }
}
