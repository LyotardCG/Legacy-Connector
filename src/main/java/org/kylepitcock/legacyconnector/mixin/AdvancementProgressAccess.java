package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.advancements.AdvancementProgress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The criteria and requirements of an advancement progress (private in 1.21): 1.12 mods read them as the fields {@code criteria} and {@code requirements}. */
@Mixin(AdvancementProgress.class)
public interface AdvancementProgressAccess {
    @Accessor("criteria")
    java.util.Map<String, net.minecraft.advancements.CriterionProgress> legacyconnector$criteria();

    @Accessor("requirements")
    String[][] legacyconnector$requirements();
}
