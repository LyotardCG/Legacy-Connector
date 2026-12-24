package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.net.minecraftforge.event.entity.living.ZombieEvent;
import legacyconnector.v1_20_1.net.minecraftforge.event.entity.living.ZombieEvent$SummonAidEvent;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import org.junit.jupiter.api.Test;

/** Forge's SummonAidEvent answers as Forge 47 read them, and the event is posted only while a legacy listener exists. */
class ZombieAid1201Test {
    private static ZombieEvent$SummonAidEvent event(Event$Result result) {
        ZombieEvent$SummonAidEvent e = new ZombieEvent$SummonAidEvent(null, null, 1, 64, 2, null, 0.1);
        if (result != null) ForgeApi1201.eventSetResult(e, result);
        return e;
    }

    @Test
    void resultsAsForgeReadThem() {
        assertTrue(ZombieAid1201.deny(event(Event$Result.DENY)));
        assertFalse(ZombieAid1201.allow(event(Event$Result.DENY)));
        assertTrue(ZombieAid1201.allow(event(Event$Result.ALLOW)));
        assertFalse(ZombieAid1201.deny(event(Event$Result.DEFAULT)));
        assertFalse(ZombieAid1201.allow(event(null)), "no answer: the vanilla roll");
        assertFalse(ZombieAid1201.deny(null), "nothing posted: vanilla");
        assertFalse(ZombieAid1201.allow(null));
    }

    @Test
    void theGamesZombieUnlessTheListenerAllowedItsOwn() {
        assertNull(ZombieAid1201.aid(null, null));
        assertNull(ZombieAid1201.aid(event(Event$Result.ALLOW), null), "allowed without its own zombie: the game's");
        assertNull(ZombieAid1201.aid(event(Event$Result.DEFAULT), null));
    }

    @Test
    void listenedOnlyWhenALegacyListenerExists() {
        IEventBus bus = BusBuilder.builder().build();
        assertFalse(ZombieAid1201.Listeners.any(bus, ZombieEvent$SummonAidEvent.class, ZombieEvent.class), "a game without a legacy listener");
        bus.addListener(EventPriority.NORMAL, false, ZombieEvent$SummonAidEvent.class, e -> {});
        assertTrue(ZombieAid1201.Listeners.any(bus, ZombieEvent$SummonAidEvent.class, ZombieEvent.class));
        IEventBus parentOnly = BusBuilder.builder().build();
        parentOnly.addListener(EventPriority.NORMAL, false, ZombieEvent.class, e -> {});
        assertTrue(ZombieAid1201.Listeners.any(parentOnly, ZombieEvent$SummonAidEvent.class, ZombieEvent.class), "a listener of the base event");
    }
}
