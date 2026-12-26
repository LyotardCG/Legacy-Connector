package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ContainerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What the 1.12.2 view of the menu reads from it. */
@Mixin(BrewingStandMenu.class)
public interface BrewingStandMenuAccess1122 {
    @Accessor("brewingStandData")
    ContainerData legacyconnector$data();
}
