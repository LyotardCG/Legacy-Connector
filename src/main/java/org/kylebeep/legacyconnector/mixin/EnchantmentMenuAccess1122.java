package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What the 1.12.2 view of the menu reads from it. */
@Mixin(EnchantmentMenu.class)
public interface EnchantmentMenuAccess1122 {
    @Accessor("access")
    ContainerLevelAccess legacyconnector$access();
}
