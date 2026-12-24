package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.lang.reflect.Field;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.resources.SplashManager;

/** {@code SplashManager.getSplash()} answered the splash text until 1.19.2; 1.20 answers a {@code SplashRenderer} holding it ({@code forward/1.19.2}). */
public final class Splashes1192 {
    private Splashes1192() {}

    /** {@code splashManager.getSplash()}: the text of the title screen splash (the date ones included), null when the list is empty, as 1.19.2. */
    public static String splash(SplashManager manager) {
        SplashRenderer renderer = manager.getSplash();
        return renderer == null ? null : text(renderer);
    }

    private static volatile Field titleSplashField;

    /** A read of {@code TitleScreen.splash} (the text until 1.19.2; 1.20 keeps a {@code SplashRenderer}, null until the screen's first init). */
    public static String titleSplash(net.minecraft.client.gui.screens.TitleScreen screen) {
        try {
            Field f = titleSplashField;
            if (f == null) {
                f = net.minecraft.client.gui.screens.TitleScreen.class.getDeclaredField("splash");
                f.setAccessible(true);
                titleSplashField = f;
            }
            SplashRenderer renderer = (SplashRenderer) f.get(screen);
            return renderer == null ? null : text(renderer);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static volatile Field splashField;

    /** The text a {@code SplashRenderer} draws (a private field in 1.21.1). */
    static String text(SplashRenderer renderer) {
        try {
            Field f = splashField;
            if (f == null) {
                f = SplashRenderer.class.getDeclaredField("splash");
                f.setAccessible(true);
                splashField = f;
            }
            return (String) f.get(renderer);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
