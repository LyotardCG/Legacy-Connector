package org.kylebeep.legacyconnector.core.client;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import org.kylebeep.legacyconnector.forge.compat.event.TickEvents.RenderFrameEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * The moment a screen has drawn the dark background behind itself and nothing of its own yet. Up to 1.20 Forge posted its background event there for
 * every screen; NeoForge 1.21.1 posts {@code ScreenEvent.BackgroundRendered} from {@code Screen.renderBackground} only, which container screens
 * (inventory, creative inventory, chests), books, signs and command blocks replace without posting it. For those the layer posts {@link Drawn} on the
 * game bus: a class of its own, so that only listeners of legacy mods hear it (in their priorities) and modern mods keep the events they know.
 * Once per frame and screen, however many hooks the drawing passes, and not after NeoForge's own event. Costs a null check while nobody asked for it.
 */
public final class ContainerBackgrounds {
    /** Posted for a screen NeoForge posts no background event for. */
    public static final class Drawn extends Event {
        private final Screen screen;
        private final GuiGraphics graphics;

        public Drawn(Screen screen, GuiGraphics graphics) {
            this.screen = screen;
            this.graphics = graphics;
        }

        public Screen getScreen() {
            return screen;
        }

        public GuiGraphics getGuiGraphics() {
            return graphics;
        }
    }

    private static volatile IEventBus bus;
    /** The screens told about in this frame. Render thread. */
    private static final Set<Screen> TOLD = Collections.newSetFromMap(new IdentityHashMap<>());

    private ContainerBackgrounds() {}

    /** Adds a listener on the game bus. */
    public static void listen(EventPriority priority, Consumer<Drawn> listener) {
        listen(net.minecraftforge.common.MinecraftForge.EVENT_BUS, priority, listener);
    }

    static synchronized void listen(IEventBus on, EventPriority priority, Consumer<Drawn> listener) {
        if (bus != on) {
            on.addListener(EventPriority.HIGHEST, false, RenderFrameEvent.Pre.class, e -> TOLD.clear());
            on.addListener(EventPriority.HIGHEST, false, ScreenEvent.BackgroundRendered.class, e -> TOLD.add(e.getScreen()));
            bus = on;
        }
        on.addListener(priority, false, Drawn.class, listener);
    }

    /** Called by the mixins and the hosted legacy screens, after the dark background and before the screen's own picture. */
    public static void drawn(Screen screen, GuiGraphics graphics) {
        var on = bus;
        if (on != null && screen != null && graphics != null && TOLD.add(screen)) on.post(new Drawn(screen, graphics));
    }
}
