package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.kylebeep.legacyconnector.v1_13_2.migrate.Blocks1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Blocks got loot tables in 1.14: a block of a 1.13 mod that has none drops what 1.13 dropped, instead of nothing. */
@Mixin(BlockBehaviour.class)
public abstract class BlockWithoutLootTable1132Mixin {
    @WrapOperation(method = "getDrops", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"),
            require = 0)
    private ObjectArrayList<ItemStack> legacyconnector$withoutTable(LootTable table, LootParams params, Operation<ObjectArrayList<ItemStack>> original,
            @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) LootParams.Builder builder) {
        if (table == LootTable.EMPTY && (Object) this instanceof Block block) {
            var drops = Blocks1132.withoutTable(block, state, builder);
            if (drops != null) return new ObjectArrayList<>(drops);
        }
        return original.call(table, params);
    }
}
