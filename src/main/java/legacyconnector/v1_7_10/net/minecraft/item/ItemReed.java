package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** An item that places a block when used (sugar cane, cauldrons, brewing stands, repeaters). */
public class ItemReed extends Item {
    /** Phantom field: accesses are redirected to {@code mcc$get$field_150935_a}. */
    private Block field_150935_a;
    private Block mcc$block;

    public ItemReed(Block block) {
        this.mcc$block = block;
    }

    /** The wrapper of a vanilla reed-like item (sugar cane, cauldron, repeater...): the class identity of 1.7.10 without its legacy placement (the modern item places). */
    public ItemReed(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    /** The block the item places. For a vanilla item it is looked up on first use: the items are made while the blocks may still be initialising. */
    public static Block mcc$get$field_150935_a(ItemReed item) {
        if (item.mcc$block == null && item.mcc$vanilla != null) item.mcc$block = Block.getBlockFromName(mcc$blockName(item.mcc$vanilla.legacyName()));
        return item.mcc$block;
    }

    public static void mcc$set$field_150935_a(ItemReed item, Block block) {
        item.mcc$block = block;
    }

    /** 1.7.10's name of the block a vanilla reed-like item places (the two diodes place their unpowered block). */
    static String mcc$blockName(String itemName) {
        String name = itemName.substring(itemName.indexOf(':') + 1);
        return name.equals("repeater") || name.equals("comparator") ? "unpowered_" + name : name;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (mcc$vanilla != null) return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        Block placed = mcc$get$field_150935_a(this);
        if (placed == null) return false;
        Block target = world.getBlock(x, y, z);
        if (target == Blocks.snow_layer && (world.getBlockMetadata(x, y, z) & 7) < 1) {
            side = 1;
        } else if (target != Blocks.vine && target != Blocks.tallgrass && target != Blocks.deadbush && !target.isReplaceable(world, x, y, z)) {
            switch (side) {
                case 0 -> y--;
                case 1 -> y++;
                case 2 -> z--;
                case 3 -> z++;
                case 4 -> x--;
                case 5 -> x++;
                default -> { }
            }
        }
        if (!player.canPlayerEdit(x, y, z, side, stack)) return false;
        if (stack.mcc$count() == 0) return false;
        if (!world.canPlaceEntityOnSide(placed, x, y, z, false, side, null, stack)) return false;
        int meta = placed.onBlockPlaced(world, x, y, z, side, hitX, hitY, hitZ, 0);
        if (world.setBlock(x, y, z, placed, meta, 3)) {
            if (world.getBlock(x, y, z) == placed) {
                placed.onBlockPlacedBy(world, x, y, z, player, stack);
                placed.onPostBlockPlaced(world, x, y, z, meta);
            }
            world.mcc$playPlaceSound(placed, x, y, z);
            stack.mcc$setCount(stack.mcc$count() - 1);
        }
        return true;
    }
}
