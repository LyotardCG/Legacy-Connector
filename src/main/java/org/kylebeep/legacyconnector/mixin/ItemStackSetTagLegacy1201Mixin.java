package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyStackTag;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LiveItemTag;
import org.spongepowered.asm.mixin.Mixin;

/** {@code ItemStack.setTag} up to 1.20.4, put back for mods' injections (priority: before their mixins); see {@link LegacyStackTag}. */
@Mixin(value = ItemStack.class, priority = 100)
public abstract class ItemStackSetTagLegacy1201Mixin implements LegacyStackTag {
    @Override
    public void setTag(CompoundTag tag) {
        LiveItemTag.replace((ItemStack) (Object) this, tag);
    }
}
