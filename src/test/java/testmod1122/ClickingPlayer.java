package testmod1122;

import java.util.function.UnaryOperator;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A player with one hand and no game behind it: records the stack an entity is clicked with. */
public class ClickingPlayer extends EntityPlayer {
    public ItemStack held, seen;
    /** What the click leaves in the hand. */
    public UnaryOperator<ItemStack> click;

    public ClickingPlayer(World world) {
        super(world, null);
    }

    /** Without the constructor, which needs a world. */
    @SuppressWarnings("removal")
    public static ClickingPlayer of(ItemStack held) throws ReflectiveOperationException {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        ClickingPlayer p = (ClickingPlayer) ((sun.misc.Unsafe) f.get(null)).allocateInstance(ClickingPlayer.class);
        p.held = held;
        p.click = s -> s;
        return p;
    }

    @Override
    public ItemStack getHeldItem(EnumHand hand) {
        return held;
    }

    @Override
    public void setHeldItem(EnumHand hand, ItemStack stack) {
        held = stack;
    }

    @Override
    public EnumActionResult interactOn(Entity entity, EnumHand hand) {
        seen = held;
        held = click.apply(held);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }
}
