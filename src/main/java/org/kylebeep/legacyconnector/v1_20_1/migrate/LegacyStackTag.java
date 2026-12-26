package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.nbt.CompoundTag;

/**
 * {@code ItemStack.setTag(CompoundTag)} up to 1.20.4, which the layer's {@code ItemStackSetTagLegacy1201Mixin} puts back on {@code ItemStack} (an {@code E}
 * row of {@code mixin-targets.tsv}): mods' injections into it apply there, and {@link ItemStackNbt#setTag} calls it for every tag legacy code sets.
 */
public interface LegacyStackTag {
    void setTag(CompoundTag tag);
}
