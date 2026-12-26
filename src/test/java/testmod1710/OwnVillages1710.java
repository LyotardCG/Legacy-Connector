package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.MapGenVillage;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.InitMapGenEvent;

/** A mod's villages in the place of the game's, given to the world generator the way Forge offered. */
public class OwnVillages1710 extends MapGenVillage {
    public static class Handler {
        @SubscribeEvent
        public void onInitMapGen(InitMapGenEvent event) {
            if (event.type == InitMapGenEvent.EventType.VILLAGE) event.newGen = new OwnVillages1710();
            if (event.type == InitMapGenEvent.EventType.MINESHAFT) throw new IllegalStateException("a broken handler");
        }
    }
}
