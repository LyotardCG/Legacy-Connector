package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * A stack's {@code getComponents} that re-enters itself answers with the stack's own components. Mods hook this method and code it calls
 * (an enchantment helper whose hook reads the same stack's components again), and two such hooks can call each other without end:
 * a stack overflow the moment the stack is read (one mod's stored-enchantment lookup inside another's enchantment category check).
 * The wrapper sits around every mod's hook of the method, so the outer call still runs them all; only the nested call on the same stack
 * skips them. A plain field, not a thread local: this method runs for every stack read, and a stack read on two threads at once only
 * means the second read sees the stack's own components.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackComponentsReentryMixin {
    @Shadow @Final private PatchedDataComponentMap components;

    @Unique
    private boolean legacyconnector$readingComponents;

    @WrapMethod(method = "getComponents")
    private DataComponentMap legacyconnector$noReentry(Operation<DataComponentMap> original) {
        if (legacyconnector$readingComponents) return ((ItemStack) (Object) this).isEmpty() ? DataComponentMap.EMPTY : components;
        legacyconnector$readingComponents = true;
        try {
            return original.call();
        } finally {
            legacyconnector$readingComponents = false;
        }
    }
}
