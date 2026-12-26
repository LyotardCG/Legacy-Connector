package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;

/** A {@link ClickingPlayer} whose slot hands out another object than the one put there, as the game's slots do once their stacks were written back. */
public class CopyingPlayer extends ClickingPlayer {
    private CopyingPlayer() {
        super(null);
    }

    @SuppressWarnings("removal")
    public static CopyingPlayer of(ItemStack held) throws ReflectiveOperationException {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        CopyingPlayer p = (CopyingPlayer) ((sun.misc.Unsafe) f.get(null)).allocateInstance(CopyingPlayer.class);
        p.held = held;
        return p;
    }

    @Override
    public void setHeldItem(EnumHand hand, ItemStack stack) {
        held = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }
}
