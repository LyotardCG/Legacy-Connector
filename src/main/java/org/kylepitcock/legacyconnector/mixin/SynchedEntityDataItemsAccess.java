package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets {@code LegacyEntityData.defineLate} grow an entity's data: 1.16 mods defined data on an entity after it was made ({@code define} in an
 * {@code EntityConstructing} handler, whose class reserves the ids in its static initializer on that first call), which 1.21.1's fixed array does not allow.
 */
@Mixin(SynchedEntityData.class)
public interface SynchedEntityDataItemsAccess {
    @Mutable
    @Accessor("itemsById")
    void legacyconnector$setItemsById(SynchedEntityData.DataItem<?>[] items);
}
