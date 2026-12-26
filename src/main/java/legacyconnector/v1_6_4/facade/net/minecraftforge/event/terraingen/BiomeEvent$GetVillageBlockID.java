package legacyconnector.v1_6_4.facade.net.minecraftforge.event.terraingen;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;

/** Facade of the 1.7.10 shim's {@code BiomeEvent.GetVillageBlockID} for 1.4.7 to 1.6.4 mods: blocks as ids. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BiomeEvent$GetVillageBlockID {
    private BiomeEvent$GetVillageBlockID() {}

    /** {@code event.original}: the id of the block the village would use. */
    public static int mcc$get$original(legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.BiomeEvent.GetVillageBlockID self) {
        return self.original == null ? 0 : Ids.blockId(self.original);
    }

    /** {@code event.replacement}: the id a listener set. Until then it is the third constructor argument, which the village code fills with the metadata. */
    public static int mcc$get$replacement(legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.BiomeEvent.GetVillageBlockID self) {
        return self.replacement == null ? self.type : Ids.blockId(self.replacement);
    }

    /** {@code event.replacement = id}. */
    public static void mcc$set$replacement(legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.BiomeEvent.GetVillageBlockID self, int id) {
        self.replacement = Ids.blockOrAir(id);
    }
}
