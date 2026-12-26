package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 {@code BlockChest} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BlockChest {
    private BlockChest() {}

    /** 1.6.4 {@code chestType}: 0 the normal chest, 1 the trapped one. */
    public static int mcc$get$chestType(legacyconnector.v1_7_10.net.minecraft.block.BlockChest self) {
        return self.field_149956_a;
    }
}
