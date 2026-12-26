package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.ItemMap;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.storage.MapData;

/** A map item as a 1.12.2 mod writes one: its own data class under its own name. */
public class OwnMaps1122 extends ItemMap {
    public static class Data extends MapData {
        public Data(String name) {
            super(name);
        }
    }

    public final Data data = new Data("treasuremap_7");

    @Override
    public MapData getMapData(ItemStack stack, World world) {
        return data;
    }
}
