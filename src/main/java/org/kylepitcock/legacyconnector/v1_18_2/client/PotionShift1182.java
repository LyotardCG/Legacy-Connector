package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.NeverPosted1182;

/**
 * Forge 36-40's {@code PotionShiftEvent} ({@code GuiScreenEvent}/{@code ScreenEvent}): posted when an inventory screen moved itself aside for the
 * player's effects, cancelled to keep it in place (JEI, ClientTweaks). Since 1.19 the game never moves the screen (the effects go beside it, compact
 * when there is no room), and Forge 41 removed the event; nothing is left to cancel, so it links and is never posted ({@link NeverPosted1182}).
 */
public class PotionShift1182 extends Event implements ICancellableEvent, NeverPosted1182 {
    private final Screen screen;

    public PotionShift1182(Screen screen) {
        this.screen = screen;
    }

    public Screen getScreen() {
        return screen;
    }
}
