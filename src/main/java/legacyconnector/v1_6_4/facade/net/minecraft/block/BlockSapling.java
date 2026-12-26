package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 shim's {@code BlockSapling} for 1.6.4 mods: the sapling names. Never instantiated. */
public final class BlockSapling {
    private BlockSapling() {}

    private static final String[] WOOD_TYPES = {"oak", "spruce", "birch", "jungle"};

    /** 1.6.4 {@code WOOD_TYPES}: the names of the four saplings (1.7.10's array has six). */
    public static String[] mcc$get$WOOD_TYPES() {
        return WOOD_TYPES;
    }
}
