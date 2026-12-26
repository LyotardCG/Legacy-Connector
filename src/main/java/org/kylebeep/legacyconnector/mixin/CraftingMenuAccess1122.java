package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The menu's access, for the 1.12.2 view of the menu. */
@Mixin(CraftingMenu.class)
public interface CraftingMenuAccess1122 {
    @Accessor("access")
    ContainerLevelAccess legacyconnector$access();
}
