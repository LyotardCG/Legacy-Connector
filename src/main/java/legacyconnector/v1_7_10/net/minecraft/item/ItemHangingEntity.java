package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityHanging;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityPainting;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.util.Direction;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** 1.7.10's painting and item frame items: hang their entity on the side of the block that was clicked. */
public class ItemHangingEntity extends Item {
    private final Class<?> hangingEntityClass;

    /** The vanilla painting and item frame: the modern items place their own entities. */
    public ItemHangingEntity(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
        this.hangingEntityClass = info.legacyName().endsWith("painting") ? EntityPainting.class : EntityItemFrame.class;
    }

    /** {@code entityClass}: {@code EntityPainting} or {@code EntityItemFrame}; any other class places nothing, as in the original. */
    public ItemHangingEntity(Class<?> entityClass) {
        this.hangingEntityClass = entityClass;
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabDecorations);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (mcc$vanilla != null) return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        if (side == 0 || side == 1) return false;
        EntityHanging hanging = mcc$create(world, x, y, z, Direction.facingToDirection[side]);
        if (!player.canPlayerEdit(x, y, z, side, stack)) return false;
        if (hanging != null && hanging.onValidSurface()) {
            if (!world.isRemote) world.spawnEntityInWorld(hanging);
            stack.mcc$setCount(stack.mcc$count() - 1);
        }
        return true;
    }

    private EntityHanging mcc$create(World world, int x, int y, int z, int direction) {
        if (hangingEntityClass == EntityPainting.class) return new EntityPainting(world, x, y, z, direction);
        return hangingEntityClass == EntityItemFrame.class ? new EntityItemFrame(world, x, y, z, direction) : null;
    }
}
