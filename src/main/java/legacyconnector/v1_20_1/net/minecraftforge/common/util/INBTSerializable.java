package legacyconnector.v1_20_1.net.minecraftforge.common.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;

/**
 * Forge 1.20.1's {@code INBTSerializable}: {@code serializeNBT()} / {@code deserializeNBT(tag)}. NeoForge 1.21.1's version takes a registry provider; this
 * one answers the new methods through the old ones (what mod classes implement and call), so NeoForge code can save the object too. The old methods default
 * to the new ones for a mod class that inherits them from a NeoForge class instead (an {@code ItemStackHandler} subclass that also implements a mod
 * interface extending this one); a class must override one of the pair, as it had to on 1.20.1.
 */
public interface INBTSerializable<T extends Tag> extends net.minecraftforge.common.util.INBTSerializable<T> {
    default T serializeNBT() {
        return serializeNBT(legacyconnector.v1_20_1.ForgeApi1201.registries());
    }

    default void deserializeNBT(T nbt) {
        deserializeNBT(legacyconnector.v1_20_1.ForgeApi1201.registries(), nbt);
    }

    @Override
    default T serializeNBT(HolderLookup.Provider provider) {
        return serializeNBT();
    }

    @Override
    default void deserializeNBT(HolderLookup.Provider provider, T nbt) {
        deserializeNBT(nbt);
    }
}
