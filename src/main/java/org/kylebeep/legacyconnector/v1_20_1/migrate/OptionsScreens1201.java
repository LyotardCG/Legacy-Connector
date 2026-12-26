package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

/**
 * A 1.20.1 (or older) mod's own {@code OptionsSubScreen}. The class only kept the screen to go back to and the options; the screen placed its own title,
 * buttons and list in {@code init()}. Since 1.21 its {@code init()} builds all of that and asks the new abstract {@code addOptions()}, so the mod's
 * {@code super.init()} would put a second title and an empty list over the screen ({@code mc-calls.tsv}, {@code mc-defaults.tsv}).
 */
public final class OptionsScreens1201 {
    private OptionsScreens1201() {}

    /** {@code super.init()} of a mod's options screen: nothing, or what the game's own screen does when the mod extends one of those. */
    public static void init(OptionsSubScreen screen) {
        Class<?> game = screen.getClass();
        while (OwnMethods1201.belowTheGame(game)) game = game.getSuperclass();
        if (game == OptionsSubScreen.class) return;
        try {
            MethodHandles.privateLookupIn(game, MethodHandles.lookup()).findSpecial(game, "init", MethodType.methodType(void.class), game).invoke(screen);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    public static void addOptions(Object screen) {}

    /** The window changed its size: the screen builds itself again, as every screen without its own answer does (1.21's class only moves its list). */
    public static void repositionElements(Object screen) {
        try {
            Method rebuild = Screen.class.getDeclaredMethod("rebuildWidgets");
            rebuild.setAccessible(true);
            rebuild.invoke(screen);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
