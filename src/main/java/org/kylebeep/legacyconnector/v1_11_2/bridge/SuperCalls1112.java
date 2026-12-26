package org.kylebeep.legacyconnector.v1_11_2.bridge;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;

/**
 * {@code super} calls of hooks 1.12 gave another shape. The mod's class overrides the old shape and got the new one as a bridge to it, so the new method can not be
 * called on the object (it would come back to the mod). It is called as the mod's compiler did it: the method of the game class above the mod's own ones, whatever
 * is overridden below. A crop's {@code super.getDrops} answers its seeds too, not only what every block drops.
 */
public final class SuperCalls1112 {
    private static final ClassValue<MethodHandle> DROPS = above("getDrops",
            MethodType.methodType(void.class, NonNullList.class, IBlockAccess.class, BlockPos.class, IBlockState.class, int.class), Block.class);
    private static final ClassValue<MethodHandle> SUB_BLOCKS = above("getSubBlocks", MethodType.methodType(void.class, CreativeTabs.class, NonNullList.class), Block.class);
    private static final ClassValue<MethodHandle> SUB_ITEMS = above("getSubItems", MethodType.methodType(void.class, CreativeTabs.class, NonNullList.class), Item.class);

    private SuperCalls1112() {}

    private static ClassValue<MethodHandle> above(String name, MethodType type, Class<?> base) {
        return new ClassValue<>() {
            @Override
            protected MethodHandle computeValue(Class<?> mods) {
                Class<?> game = mods;
                while (game != base && !game.getName().startsWith("legacyconnector.")) game = game.getSuperclass();
                try {
                    return MethodHandles.privateLookupIn(game, MethodHandles.lookup()).findSpecial(game, name, type, game).asType(type.insertParameterTypes(0, base));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(game.getName() + "." + name, e);
                }
            }
        };
    }

    public static List<ItemStack> drops(Block block, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        NonNullList<ItemStack> drops = NonNullList.create();
        try {
            DROPS.get(block.getClass()).invokeExact(block, drops, world, pos, state, fortune);
        } catch (Throwable t) {
            throw thrown(t);
        }
        return drops;
    }

    public static void subBlocks(Block block, CreativeTabs tab, NonNullList<ItemStack> list) {
        try {
            SUB_BLOCKS.get(block.getClass()).invokeExact(block, tab, list);
        } catch (Throwable t) {
            throw thrown(t);
        }
    }

    public static void subItems(Item item, CreativeTabs tab, NonNullList<ItemStack> list) {
        try {
            SUB_ITEMS.get(item.getClass()).invokeExact(item, tab, list);
        } catch (Throwable t) {
            throw thrown(t);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> RuntimeException thrown(Throwable t) throws T {
        throw (T) t;
    }
}
