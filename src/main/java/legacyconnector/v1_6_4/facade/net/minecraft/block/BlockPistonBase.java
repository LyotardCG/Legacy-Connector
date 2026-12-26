package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 shim's {@code BlockPistonBase} for 1.4.7 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BlockPistonBase {
    private BlockPistonBase() {}

    /** {@code getPistonExtensionTexture()}: the tile of the piston's head in terrain.png, 106 for a sticky piston and 107 for a plain one. */
    public static int getPistonExtensionTexture(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase self) {
        return self.mcc$sticky() ? 106 : 107;
    }
}
