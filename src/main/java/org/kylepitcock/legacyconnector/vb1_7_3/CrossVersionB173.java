package org.kylepitcock.legacyconnector.vb1_7_3;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.core.crossversion.CrossVersion;

/** The Beta 1.7.3 family's game objects for {@link CrossVersion}. */
public final class CrossVersionB173 {
    private static final String F = "b1.7.3";

    private CrossVersionB173() {}

    public static void install() {
        CrossVersion.register(F, "itemstack", legacyconnector.vb1_7_3.net.minecraft.item.ItemStack.class, net.minecraft.world.item.ItemStack.class,
                o -> StacksB173.toModern((legacyconnector.vb1_7_3.net.minecraft.item.ItemStack) o),
                o -> StacksB173.toLegacy(modernStack(o)));
        CrossVersion.register(F, "item", legacyconnector.vb1_7_3.net.minecraft.item.Item.class, net.minecraft.world.item.Item.class,
                o -> StacksB173.modernItem(((legacyconnector.vb1_7_3.net.minecraft.item.Item) o).id, 0),
                o -> {
                    var s = StacksB173.toLegacy(modernStack(o));
                    return s == null ? null : s.getItem();
                });
        CrossVersion.register(F, "block", legacyconnector.vb1_7_3.net.minecraft.block.Block.class, net.minecraft.world.level.block.Block.class,
                o -> BlocksB173.modernBlock(((legacyconnector.vb1_7_3.net.minecraft.block.Block) o).id),
                o -> {
                    int id = BlocksB173.legacyId(state(o));
                    var blocks = legacyconnector.vb1_7_3.net.minecraft.block.Block.BLOCKS;
                    return id > 0 && id < blocks.length ? blocks[id] : null;
                });
        CrossVersion.register(F, "world", legacyconnector.vb1_7_3.net.minecraft.world.World.class, Level.class,
                o -> ((legacyconnector.vb1_7_3.net.minecraft.world.World) o).mcc$level(),
                o -> legacyconnector.vb1_7_3.net.minecraft.world.World.mcc$wrap(o instanceof Level l ? l
                        : o instanceof net.minecraft.world.level.ServerLevelAccessor s ? s.getLevel() : null));
        CrossVersion.register(F, "entity", legacyconnector.vb1_7_3.net.minecraft.entity.Entity.class, net.minecraft.world.entity.Entity.class,
                o -> ((legacyconnector.vb1_7_3.net.minecraft.entity.Entity) o).mcc$modern,
                o -> EntityViewsB173.wrap((net.minecraft.world.entity.Entity) o));
        CrossVersion.register(F, "nbt", legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound.class, net.minecraft.nbt.CompoundTag.class,
                o -> NbtB173.toModern((legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound) o),
                o -> NbtB173.fromModern((net.minecraft.nbt.CompoundTag) o));
        CrossVersion.register(F, "tileentity", legacyconnector.vb1_7_3.net.minecraft.block.entity.BlockEntity.class, net.minecraft.world.level.block.entity.BlockEntity.class,
                o -> ((legacyconnector.vb1_7_3.net.minecraft.block.entity.BlockEntity) o).mcc$host,
                o -> BlockEntityViewsB173.wrap((net.minecraft.world.level.block.entity.BlockEntity) o));
    }

    static net.minecraft.world.item.ItemStack modernStack(Object o) {
        if (o instanceof net.minecraft.world.item.ItemStack s) return s;
        if (o instanceof net.minecraft.world.level.ItemLike i) return new net.minecraft.world.item.ItemStack(i);
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    static BlockState state(Object o) {
        if (o instanceof BlockState s) return s;
        return ((net.minecraft.world.level.block.Block) o).defaultBlockState();
    }
}
