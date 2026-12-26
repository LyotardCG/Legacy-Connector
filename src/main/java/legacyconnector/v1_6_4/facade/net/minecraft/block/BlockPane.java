package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 shim's {@code BlockPane} for 1.4.7 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BlockPane {
    private BlockPane() {}

    /** {@code getSideTextureIndex()}: the tile of the pane's edge in the block's sprite sheet. */
    public static int getSideTextureIndex(legacyconnector.v1_7_10.net.minecraft.block.BlockPane self) {
        return self.mcc$sideTextureIndex();
    }
}
