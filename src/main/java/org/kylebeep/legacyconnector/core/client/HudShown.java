package org.kylebeep.legacyconnector.core.client;

import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/**
 * F1. From Beta 1.7.3 to 1.20.1 the game did not call its HUD at all while it was hidden and no screen was open ({@code EntityRenderer}, later
 * {@code GameRenderer.render}: {@code if (!options.hideGui || screen != null) gui.render(...)}, read in every version's client): no overlay of a mod was
 * drawn and no overlay event was posted. 1.21.1 calls it always and leaves only its own layers out, so old mods' overlays stayed on the screen.
 */
public final class HudShown {
    /** The events posted from inside the HUD, with their subclasses. */
    private static final Set<String> HUD_EVENTS = Set.of(
            "net.neoforged.neoforge.client.event.RenderGuiEvent",
            "net.neoforged.neoforge.client.event.RenderGuiLayerEvent",
            "net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent");

    private HudShown() {}

    /** Whether the old game would draw its HUD, and what mods add to it, in this frame. */
    public static boolean now() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null || mc.options == null || !mc.options.hideGui || mc.screen != null;
    }

    /** By name: also asked where the client's classes are not there. */
    public static boolean isHudEvent(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) if (HUD_EVENTS.contains(c.getName())) return true;
        return false;
    }

    /** An old mod's listener of one of NeoForge's own HUD events, which come with a hidden HUD too. */
    public static <T> Consumer<T> listener(Consumer<T> listener) {
        return event -> {
            if (now()) listener.accept(event);
        };
    }
}
