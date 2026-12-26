package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import org.kylebeep.legacyconnector.v1_12_2.bridge.LootPoolProvenance1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Captures the table as the file made it, right before Forge 1.20.1 posts the loot table load event (see {@link LootPoolProvenanceMixin}). */
@Mixin(value = net.minecraftforge.common.ForgeHooks.class, remap = false)
public abstract class LootPoolProvenanceForgeMixin {
    @WrapOperation(method = "loadLootTable", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/event/ForgeEventFactory;loadLootTable(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/world/level/storage/loot/LootTable;)Lnet/minecraft/world/level/storage/loot/LootTable;"), require = 0)
    private static LootTable legacyconnector$captureLootSource(ResourceLocation id, LootTable table, Operation<LootTable> original) {
        LootPoolProvenance1122.capture(table);
        return original.call(id, table);
    }
}
