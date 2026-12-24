package legacyconnector.vb1_7_3.net.minecraft.item;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.util.math.MathHelper;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta 1.7.3 {@code ItemDoor}: places a wooden (64) or iron (71) door on the top face, facing away from the player, hinged towards the
 * neighbouring door or the side with more solid blocks.
 */
public class DoorItem extends Item {
    private final Material material;

    public DoorItem(int id, Material material) {
        super(id);
        this.material = material;
        setMaxCount(1);
    }

    @Override
    public boolean useOnBlock(ItemStack stack, PlayerEntity player, World world, int x, int y, int z, int side) {
        if (side != 1) return false;
        y++;
        // a vanilla door item view is built without its constructor: its id (330 = iron door) tells the material
        boolean wood = material != null ? material == Material.WOOD : id != 330;
        Block block = Block.BLOCKS[wood ? 64 : 71];
        if (block == null || !block.canPlaceAt(world, x, y, z)) return false;
        int rotation = MathHelper.floor((double) ((player.yaw + 180.0F) * 4.0F / 360.0F) - 0.5D) & 3;
        int dx = rotation == 1 ? -1 : rotation == 3 ? 1 : 0;
        int dz = rotation == 0 ? 1 : rotation == 2 ? -1 : 0;
        int left = (world.shouldSuffocate(x - dx, y, z - dz) ? 1 : 0) + (world.shouldSuffocate(x - dx, y + 1, z - dz) ? 1 : 0);
        int right = (world.shouldSuffocate(x + dx, y, z + dz) ? 1 : 0) + (world.shouldSuffocate(x + dx, y + 1, z + dz) ? 1 : 0);
        boolean doorLeft = world.getBlockId(x - dx, y, z - dz) == block.id || world.getBlockId(x - dx, y + 1, z - dz) == block.id;
        boolean doorRight = world.getBlockId(x + dx, y, z + dz) == block.id || world.getBlockId(x + dx, y + 1, z + dz) == block.id;
        if (doorLeft && !doorRight || right > left) rotation = (rotation - 1 & 3) + 4;
        world.setBlock(x, y, z, block.id, rotation);
        world.setBlock(x, y + 1, z, block.id, rotation + 8);
        stack.count--;
        return true;
    }
}
