package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderLivingEvent;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.Test;

/** RenderLivingEvent.Specials around the name tag of a mob its own legacy renderer draws, as Forge 1.12.2 posted them. */
class NameTagEvents1122Test {
    private static final List<String> CALLS = new ArrayList<>();

    public static final class Listener {
        boolean cancel;

        @SubscribeEvent
        public void onPre(RenderLivingEvent.Specials.Pre<?> e) {
            CALLS.add("pre " + e.getX());
            if (cancel) e.setCanceled(true);
        }

        @SubscribeEvent
        public void onPost(RenderLivingEvent.Specials.Post<?> e) {
            CALLS.add("post " + e.getX());
        }
    }

    @Test
    void cancellingPreHidesTheTag() {
        Listener listener = new Listener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            CALLS.clear();
            RenderLivingBase.mcc$betweenSpecials(null, null, 1, 2, 3, () -> CALLS.add("tag"));
            assertEquals(List.of("pre 1.0", "tag", "post 1.0"), CALLS);
            CALLS.clear();
            listener.cancel = true;
            RenderLivingBase.mcc$betweenSpecials(null, null, 1, 2, 3, () -> CALLS.add("tag"));
            assertEquals(List.of("pre 1.0"), CALLS);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }
}
