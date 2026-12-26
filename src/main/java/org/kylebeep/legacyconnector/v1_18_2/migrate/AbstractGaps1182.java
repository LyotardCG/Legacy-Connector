package org.kylebeep.legacyconnector.v1_18_2.migrate;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Methods later versions made abstract that a 1.18.2 class could leave out ({@code forward/1.18.2/mc-defaults.tsv}). */
public final class AbstractGaps1182 {
    private AbstractGaps1182() {}

    /**
     * Shift-click in a menu that never wrote it: nothing moves. The old base method answered the clicked stack, and the click handler repeats while the
     * answer matches the slot, which hung the game.
     */
    public static ItemStack quickMoveStack(Object menu, Player player, int slot) {
        return ItemStack.EMPTY;
    }

    /** {@code super.quickMoveStack(player, slot)} of a menu's own shift-click: the old body, the stack in the slot (1.16.5: empty for a slot that is null). */
    public static ItemStack superQuickMoveStack(Object menu, Player player, int slot) {
        net.minecraft.world.inventory.Slot clicked = ((net.minecraft.world.inventory.AbstractContainerMenu) menu).slots.get(slot);
        return clicked == null ? ItemStack.EMPTY : clicked.getItem();
    }

    /** {@code MultifaceBlock.getSpreader()} (abstract since 1.19): the default spreading 1.17 and 1.18 had in the block itself. */
    public static net.minecraft.world.level.block.MultifaceSpreader getSpreader(Object block) {
        return new net.minecraft.world.level.block.MultifaceSpreader((net.minecraft.world.level.block.MultifaceBlock) block);
    }

    public static net.minecraft.world.item.Item cartDrop(Object cart) {
        return net.minecraft.world.item.Items.MINECART;
    }

    /** The sender of a system message (1.16 to 1.18 gave {@code sendMessage} one). */
    public static java.util.UUID nobody(net.minecraft.network.chat.Component message) {
        return net.minecraft.Util.NIL_UUID;
    }
}
