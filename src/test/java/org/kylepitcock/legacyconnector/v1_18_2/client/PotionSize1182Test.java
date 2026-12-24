package org.kylepitcock.legacyconnector.v1_18_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.junit.jupiter.api.Test;

/**
 * Forge 36 to 40 {@code ForgeHooksClient.onScreenPotionSize}: a mod laying out the inventory's effect list asks it every frame (an effect tooltip mod
 * did, and crashed the inventory on a soft link): the screen's event is posted and the result a legacy listener set comes back, DEFAULT without one.
 */
class PotionSize1182Test {
    private static final class Plain extends Screen {
        Plain() {
            super(Component.literal("test"));
        }
    }

    @Test
    void theResultALegacyListenerSetsIsAnswered() {
        Screen screen = new Plain();
        var bus = net.neoforged.bus.api.BusBuilder.builder().build();
        assertEquals(Event$Result.DEFAULT, ClientHooks1182.onScreenPotionSize(screen, bus));
        bus.addListener(ScreenEvent.RenderInventoryMobEffects.class, e -> {
            if (e.getScreen() == screen) ForgeApi1201.eventSetResult(e, Event$Result.DENY);
        });
        assertEquals(Event$Result.DENY, ClientHooks1182.onScreenPotionSize(screen, bus));
    }
}
