package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryEntry;
import org.junit.jupiter.api.Test;

/**
 * A mod's own registry entry type: Forge's {@code getRegistryType()} read {@code V} of the {@code ForgeRegistryEntry<V>} the class extends (a
 * {@code TypeToken}). Astral Sorcery 1.16's primer files constellations under it and fills its {@code IConstellation} registry from that list; the
 * entry's own class left the registry empty ("Unknown constellation" for every one).
 */
class RegistryTypeArgument1182Test {
    interface Constellation {}

    interface MajorConstellation extends Constellation {}

    abstract static class BaseConstellation extends ForgeRegistryEntry<Constellation> implements Constellation {}

    static final class Major extends BaseConstellation implements MajorConstellation {}

    abstract static class Typed<T extends Constellation> extends ForgeRegistryEntry<T> {}

    static final class Bound extends Typed<MajorConstellation> {}

    static final class Unbound<T extends MajorConstellation> extends Typed<T> {}

    @Test
    void theDeclaredTypeArgumentIsTheRegistryType() {
        assertEquals(Constellation.class, RegistryNames1182.registryTypeOf(Major.class));
        assertEquals(Constellation.class, RegistryNames1182.getRegistryType(new Major()));
        assertEquals(Constellation.class, new Major().getRegistryType());
    }

    @Test
    void typeVariablesBoundBySubclassesAreFollowed() {
        assertEquals(MajorConstellation.class, RegistryNames1182.registryTypeOf(Bound.class));
        assertEquals(MajorConstellation.class, RegistryNames1182.registryTypeOf(Unbound.class));
    }

    @Test
    void aClassThatExtendsNoEntryHasNoDeclaredType() {
        assertNull(RegistryNames1182.entryTypeArgument(String.class));
        assertNull(RegistryNames1182.entryTypeArgument(net.minecraft.world.level.block.Block.class));
    }
}
