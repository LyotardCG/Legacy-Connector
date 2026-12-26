package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 shim's {@code BlockPistonExtension} for 1.4.7 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BlockPistonExtension {
    private BlockPistonExtension() {}

    /** {@code setHeadTexture(index)}: the head's face shows that tile of the block's sheet until the texture is cleared (a negative index clears it). */
    public static void setHeadTexture(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonExtension self, int index) {
        if (index < 0) self.clearHeadTexture();
        else self.func_150086_a(org.kylebeep.legacyconnector.v1_6_4.bridge.SpriteSheets147.mcc$icon(self, index));
    }
}
