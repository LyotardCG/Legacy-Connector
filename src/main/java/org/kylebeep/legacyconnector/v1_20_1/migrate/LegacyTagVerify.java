package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.nbt.CompoundTag;

/**
 * An item class with its own {@code verifyTagAfterLoad(CompoundTag)}. Read in 1.18.2, 1.19.2 and 1.20.1: {@code ItemStack} called it with a stack's tag after
 * reading the stack from NBT and at the end of {@code setTag} (a stack read from a packet got its tag that way), never when copying. Items repair their data
 * there: a tool rebuilds its stats from its materials.
 */
public interface LegacyTagVerify {
    void verifyTagAfterLoad(CompoundTag tag);
}
