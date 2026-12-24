package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.fluids.FluidStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.JeiCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * JEI 15's Forge {@code FluidHelper.getTooltip(ITooltipBuilder, FluidStack, TooltipFlag)} built a fluid ingredient's tooltip, and 1.20.1 mods hooked
 * its end to add their own lines (a fluid's temperature and state). JEI 19 builds it in {@code getTooltip(List, FluidStack, TooltipFlag)} (the class:
 * lib-classes.tsv). The old method is put back with an empty body for those hooks, and the new one (wrapped) calls it after its own body with a
 * builder that writes into its list. The mixin is applied only when a translated mixin hooks the old method (LegacyHookTargets.ONLY_WHEN_HOOKED,
 * checked by LegacyMixinPlugin while the class is prepared): without one JEI's class stays as JEI built it. Applied before other mixins of the
 * class (priority), so theirs see the put-back. Nothing happens without JEI (pseudo target).
 */
@Pseudo
@Mixin(targets = "mezz.jei.neoforge.platform.FluidHelper", remap = false, priority = 500)
public abstract class JeiFluidHelperTooltipLegacy1201Mixin {
    /** The JEI 15 method a legacy mixin hooks; its own body adds nothing (the list's lines come from JEI 19's method). */
    public void getTooltip(ITooltipBuilder tooltip, FluidStack stack, TooltipFlag flag) {}

    /**
     * JEI 19's method, wrapped whole: its compiled body reuses the slot of {@code this} for another value (JEI 19.70: {@code astore_0}), so an
     * injection at its end that reads {@code this} back failed verification and JEI did not load at all. The wrapper keeps {@code this}.
     */
    @WrapMethod(method = "getTooltip(Ljava/util/List;Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/minecraft/world/item/TooltipFlag;)V", require = 0)
    private void legacyconnector$legacyTooltip(List<Component> lines, FluidStack stack, TooltipFlag flag, Operation<Void> original) {
        original.call(lines, stack, flag);
        getTooltip((ITooltipBuilder) JeiCompat.tooltipBuilder(lines), stack, flag);
    }
}
