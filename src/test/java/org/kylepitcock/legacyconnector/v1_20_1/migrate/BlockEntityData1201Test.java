package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Round9Compat.setBlockEntityData redirects every 1.20.1 {@code BlockItem.setBlockEntityData} call; only a {@code Patterns} list of banner layers
 * changes anything. Every other call must leave the stack exactly as 1.21.1's own method does.
 */
class BlockEntityData1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static void sameAsNative(CompoundTag tag) {
        ItemStack redirected = new ItemStack(Items.CHEST);
        ItemStack original = new ItemStack(Items.CHEST);
        Round9Compat.setBlockEntityData(redirected, BlockEntityType.CHEST, tag == null ? null : tag.copy());
        BlockItem.setBlockEntityData(original, BlockEntityType.CHEST, tag == null ? null : tag.copy());
        assertEquals(original.getComponentsPatch(), redirected.getComponentsPatch(), "components for " + tag);
        assertEquals(original.getCount(), redirected.getCount());
        assertNull(redirected.get(DataComponents.BANNER_PATTERNS), "no banner layers for " + tag);
    }

    @Test
    void plainDataIsTheNativeCall() {
        CompoundTag tag = new CompoundTag();
        tag.putString("CustomName", "\"Box\"");
        tag.putInt("Lock", 3);
        sameAsNative(tag);
    }

    @Test
    void emptyDataIsTheNativeCall() {
        sameAsNative(new CompoundTag());
    }

    @Test
    void aPatternsKeyThatIsNoLayerListIsTheNativeCall() {
        CompoundTag strings = new CompoundTag();
        ListTag list = new ListTag();
        list.add(StringTag.valueOf("not a layer"));
        strings.put("Patterns", list);
        sameAsNative(strings);

        CompoundTag empty = new CompoundTag();
        empty.put("Patterns", new ListTag());
        sameAsNative(empty);

        CompoundTag notAList = new CompoundTag();
        notAList.putString("Patterns", "x");
        sameAsNative(notAList);
    }

    @Test
    void existingDataIsReplacedAsNatively() {
        CompoundTag first = new CompoundTag();
        first.putInt("A", 1);
        CompoundTag second = new CompoundTag();
        second.putInt("B", 2);
        ItemStack redirected = new ItemStack(Items.CHEST);
        ItemStack original = new ItemStack(Items.CHEST);
        Round9Compat.setBlockEntityData(redirected, BlockEntityType.CHEST, first.copy());
        Round9Compat.setBlockEntityData(redirected, BlockEntityType.CHEST, second.copy());
        BlockItem.setBlockEntityData(original, BlockEntityType.CHEST, first.copy());
        BlockItem.setBlockEntityData(original, BlockEntityType.CHEST, second.copy());
        assertEquals(original.getComponentsPatch(), redirected.getComponentsPatch());
    }
}
