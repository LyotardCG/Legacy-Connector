package legacyconnector.v1_12_2.net.minecraftforge.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.entity.ItemHost1122;

/** Forge asks its listeners before any item entity is picked up, one of a mod's own class (a subclass of {@code EntityItem}) included. */
class OwnItemPickup1122Test {
    public static class Listener {
        final List<EntityItem> seen = new ArrayList<>();
        boolean cancel;
        Event.Result result = Event.Result.DEFAULT;

        @SubscribeEvent
        public void pickup(EntityItemPickupEvent e) {
            seen.add(e.getItem());
            e.setResult(result);
            if (cancel) e.setCanceled(true);
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static int pickUp(Listener listener) throws ReflectiveOperationException {
        var item = Allocated.of(EntityItem.class);
        var host = Allocated.of(ItemHost1122.class);
        Allocated.set(host, ItemHost1122.class, "legacy", item);
        Allocated.set(item, Entity.class, "mcc$entity", host);
        var player = Allocated.of(EntityPlayerMP.class);
        Allocated.set(player, Entity.class, "mcc$entity", Allocated.of(ServerPlayer.class));
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            int answer = ForgeEventFactory.onItemPickup(item, player);
            assertEquals(1, listener.seen.size(), "asked once");
            assertSame(item, listener.seen.get(0));
            return answer;
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    @Test
    void theListenersAreAskedOnce() throws ReflectiveOperationException {
        assertEquals(0, pickUp(new Listener()));
    }

    @Test
    void cancelAndAllowAreAnswered() throws ReflectiveOperationException {
        var refusing = new Listener();
        refusing.cancel = true;
        assertEquals(-1, pickUp(refusing));
        var taking = new Listener();
        taking.result = Event.Result.ALLOW;
        assertEquals(1, pickUp(taking));
    }
}
