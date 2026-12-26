package org.kylebeep.legacyconnector;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/** A client for tests that only look at its options and its screen; {@link #close} puts back what was there. */
public final class RunningGame implements AutoCloseable {
    public final Minecraft minecraft;
    private final Minecraft before;

    public RunningGame() throws ReflectiveOperationException {
        minecraft = Allocated.of(Minecraft.class);
        Allocated.set(minecraft, Minecraft.class, "options", Allocated.of(Options.class));
        before = Minecraft.getInstance();
        put(minecraft);
    }

    /** F1. */
    public void hud(boolean shown) {
        minecraft.options.hideGui = !shown;
    }

    private static void put(Minecraft value) throws ReflectiveOperationException {
        var f = Minecraft.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(null, value);
    }

    @Override
    public void close() throws ReflectiveOperationException {
        put(before);
    }
}
