package org.kylebeep.legacyconnector.v1_20_1.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.javafmlmod.FMLModContainer;

/** What Forge up to 1.20.1 added to game classes and to its own loading context, and NeoForge 1.21.1 does not have (read in Forge's patches and classes). */
public final class ForgeMembers1201 {
    private static float lastBrightnessX;
    private static float lastBrightnessY;

    private ForgeMembers1201() {
    }

    /**
     * {@code GlStateManager.lastBrightnessX} of Forge for 1.17.1 to 1.20.1. 1.16's patch noted the last light coordinates given to
     * {@code glMultiTexCoord2f}; 1.17 has no such call, and the patch ended up in {@code _texParameter}, whose target is never {@code GL_TEXTURE1}. So
     * the field stayed 0 unless a mod wrote it, and it does here ({@code GlFixed1165} keeps 1.16's).
     */
    public static float lastBrightnessX() {
        return lastBrightnessX;
    }

    public static void lastBrightnessX(float value) {
        lastBrightnessX = value;
    }

    /** {@code GlStateManager.lastBrightnessY}: see {@link #lastBrightnessX()}. */
    public static float lastBrightnessY() {
        return lastBrightnessY;
    }

    public static void lastBrightnessY(float value) {
        lastBrightnessY = value;
    }

    /**
     * {@code ModLoadingContext.get().extension()}: what the active container's language gave as its context, set together with the container
     * ({@code setActiveContainer}). For a Java mod that is its {@code FMLJavaModLoadingContext}, from which mods take their event bus; the game's own
     * containers have none, nor has a call outside loading. A container of another language (Kotlin) answers null here too: its context class belongs to that language's library.
     */
    public static Object contextExtension(ModLoadingContext context) {
        net.neoforged.fml.ModContainer active;
        if (FMLJavaModLoadingContext.onModLoadingThread(Thread.currentThread())) {
            active = FMLJavaModLoadingContext.activeContainer(context);
        } else {
            try {
                active = context.getActiveContainer();
            } catch (RuntimeException e) {
                active = null;   // NeoForge throws without a container of the game's
            }
        }
        return active instanceof FMLModContainer ? FMLJavaModLoadingContext.get() : null;
    }
}
