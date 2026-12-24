package org.kylepitcock.legacyconnector.core.crossversion;

/**
 * A legacy mod's class that extends another legacy version's class: a 1.12.2 add-on's block that extends a 1.7.10 mod's block (an
 * add-on written for the 1.12.2 release of a mod, given the mod's 1.7.10 release). The loader adds this mark ({@code CrossVersionCalls}).
 * <p>
 * Such an object is its parent's version's object (a 1.7.10 block), but its own version's code hands it to its own version's game: a
 * registry, a helper typed with its own version's {@code Block}. There it travels as a {@link View}, one per object, which converts back to
 * the object itself ({@link CrossVersion#convert}, {@link CrossVersion#cast}), so the add-on's own casts and fields keep its object. Its own
 * version's registries register it through its parent's version ({@link Host}): under the name the add-on gave it, or, when that name is
 * already another block's (a registry override), in that block's place with its id.
 */
public interface Hybrid {

    /** The stand-in a hybrid object travels as in the version whose types it does not have. */
    interface View {
        Object mcc$hybrid();

        /** Called once the view is known as the hybrid's (its states may be built then: building them may ask for the view again). */
        default void mcc$ready() {
        }
    }

    /** The version a hybrid object belongs to (its parent's): registers it there. */
    interface Host {
        /**
         * Registers {@code hybrid} (a block or an item) under {@code namespace:path}, the name the other version's registry was given; a name
         * already registered there is a registry override, and the hybrid takes that object's place (its id, its item). Answers the modern
         * object (block or item), or null when it could not be registered.
         */
        Object register(Object hybrid, String namespace, String path);

        /**
         * The item for a hybrid block that the other version's code registered as a plain item block: the block's own version's item block,
         * so placing it runs the block's own placement. Answers the modern item, or null.
         */
        Object registerItemBlock(Object hybridBlock, String namespace, String path);

        /** A tile entity class of the other version's add-on that extends one of this version's tile entities, registered there under {@code id}. */
        void registerTileClass(Class<?> tileClass, String id);

        /** The registry name ({@code namespace:path}) the hybrid's parent class gave it in its own version, or null. */
        String defaultName(Object hybrid);

        /**
         * Registers the hybrids whose parent's own registration was held back, that no registry of the other version took, and that a block
         * field of the parent mod now holds in place of the block registered under the name the parent asked for; returns how many. The parent's release for the other version registered such objects itself (1.12.2 Botania
         * registered the blocks its {@code ModBlocks} fields hold in its own registry event, so an add-on that swapped a field in preInit had its
         * block registered); the older release registered its own in preInit, before the add-on swapped them. Called after the other version's
         * block registry event.
         */
        default int registerUnclaimed() {
            return 0;
        }

        /** The translation key (without {@code tile.}/{@code item.}) the other version's code set on the view. */
        void translationKey(Object hybrid, String key);

        /**
         * Hosts {@code tile}, a hybrid tile entity that a plain block of the other version made (an add-on's own block whose tile extends one of
         * this version's mod tiles), in {@code outer}, that block's modern block entity: this version's own hosting (world, ticking, saving,
         * client sync) runs it there. Null when this version cannot.
         */
        default Hosted hostTile(Object outer, Object tile) {
            return null;
        }
    }

    /**
     * A hybrid tile entity hosted in another version's block entity ({@link Host#hostTile}): that block entity hands the tile's life over.
     * Tags are modern {@code CompoundTag}s, levels modern {@code Level}s, typed {@code Object} here (core keeps game types out of this mark).
     */
    interface Hosted {
        Object tile();

        /** The block entity of the tile's own version that hosts it, at the outer block entity's position (not in any chunk). */
        Object host();

        void setLevel(Object level);

        void tick();

        /** The tile's data, for the outer block entity's save. */
        Object save(Object registries);

        void load(Object tag, Object registries);

        /** What the client is told (the outer block entity's update tag carries it). */
        Object updateTag(Object registries);

        void deliver(Object tag, Object registries);

        void removed();

        void chunkUnloaded();
    }

    /** A modern block entity that hosts another version's hybrid tile entity ({@link Hosted}). */
    interface Outer {
        Hosted mcc$hosted();
    }
}
