package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenVillage;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitMapGenEvent;

/** A mod's villages in the place of the game's, given to the world generator the way Forge offered. */
public class OwnVillages1122 extends MapGenVillage {
    public static class Handler {
        @SubscribeEvent
        public void onInitMapGen(InitMapGenEvent event) {
            if (event.getType() == InitMapGenEvent.EventType.VILLAGE) event.setNewGen(new OwnVillages1122());
            if (event.getType() == InitMapGenEvent.EventType.MINESHAFT) throw new IllegalStateException("a broken handler");
        }
    }
}
