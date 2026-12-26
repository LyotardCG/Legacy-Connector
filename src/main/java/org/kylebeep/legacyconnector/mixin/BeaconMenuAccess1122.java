package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What the 1.12.2 view of the menu reads from it. */
@Mixin(BeaconMenu.class)
public interface BeaconMenuAccess1122 {
    @Accessor("access")
    ContainerLevelAccess legacyconnector$access();
}
