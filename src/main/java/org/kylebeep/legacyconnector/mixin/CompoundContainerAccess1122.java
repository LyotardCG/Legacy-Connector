package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The two halves of a double chest, for the 1.12.2 view of its menu. */
@Mixin(CompoundContainer.class)
public interface CompoundContainerAccess1122 {
    @Accessor("container1")
    Container legacyconnector$first();

    @Accessor("container2")
    Container legacyconnector$second();
}
