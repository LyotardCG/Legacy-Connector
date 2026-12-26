package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;

/** A {@link ClickingPlayer} in the middle of using an item, whose slot drops a stack of none as the game's does. */
public class UsingPlayer extends ClickingPlayer {
    private UsingPlayer() {
        super(null);
    }

    @SuppressWarnings("removal")
    public static UsingPlayer of(ItemStack held) throws ReflectiveOperationException {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        UsingPlayer p = (UsingPlayer) ((sun.misc.Unsafe) f.get(null)).allocateInstance(UsingPlayer.class);
        p.held = held;
        return p;
    }

    @Override
    public void setHeldItem(EnumHand hand, ItemStack stack) {
        held = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    @Override
    public boolean isHandActive() {
        return true;
    }
}
