package testmod1122;

import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerOpenContainerEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A mod that says whether an open container may stay open. */
public class ContainerKeeper {
    public Event.Result answer = Event.Result.DEFAULT;

    @SubscribeEvent
    public void onContainer(PlayerOpenContainerEvent event) {
        event.setResult(answer);
    }
}
