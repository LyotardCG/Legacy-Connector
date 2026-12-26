package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A slot class with its own {@code initialize(ItemStack)}. Read in 1.19.2: {@code AbstractContainerMenu.initializeContents} (the server's full contents of a
 * menu) filled each slot with it, every other change with {@code set}; the game's two bodies were the same. 1.21.1 calls {@code set} in both places, so a
 * slot whose {@code set} checks the stack, or acts on a change, did that for the first contents too.
 */
public interface SlotInitialize1192 {
    void initialize(ItemStack stack);

    /** {@code slot.initialize(stack)}. */
    static void initialize(Slot slot, ItemStack stack) {
        if ((Object) slot instanceof SlotInitialize1192 own) own.initialize(stack);
        else initializeDefault(slot, stack);
    }

    /** {@code super.initialize(stack)}: the game's body. */
    static void initializeDefault(Slot slot, ItemStack stack) {
        try {
            GameSet.BODY.invokeExact(slot, stack);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** {@code Slot.set}'s own body, whatever the slot's class makes of {@code set}: the same instructions as 1.19.2's {@code initialize}. */
    final class GameSet {
        private static final java.lang.invoke.MethodHandle BODY;

        static {
            try {
                BODY = java.lang.invoke.MethodHandles.privateLookupIn(Slot.class, java.lang.invoke.MethodHandles.lookup())
                        .findSpecial(Slot.class, "set", java.lang.invoke.MethodType.methodType(void.class, ItemStack.class), Slot.class);
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }
    }
}
