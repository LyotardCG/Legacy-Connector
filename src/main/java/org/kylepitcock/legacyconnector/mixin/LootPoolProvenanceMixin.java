package org.kylepitcock.legacyconnector.mixin;

import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.storage.loot.LootDataType;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.LootPoolProvenance1122;
import org.spongepowered.asm.mixin.Mixin;

/** Remembers the json of the loot table being read, so pools a 1.12 LootTableLoadEvent handler adds can be told from the file's own (1.20.1: json in hand). */
@Mixin(LootDataType.class)
public abstract class LootPoolProvenanceMixin {
    @WrapMethod(method = {"deserialize", "m_278763_"}, remap = false, require = 0)
    private Optional<?> legacyconnector$withLootSource(ResourceLocation id, JsonElement json, ResourceManager resources, Operation<Optional<?>> original) {
        boolean table = (Object) this == LootDataType.TABLE;
        LootPoolProvenance1122.enter(table ? json : null);
        try {
            Optional<?> result = original.call(id, json, resources);
            LootPoolProvenance1122.checkHook(table, result);
            return result;
        } finally { LootPoolProvenance1122.exit(); }
    }
    @WrapOperation(method = "lambda$deserialize$3", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;loadLootTable(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/world/level/storage/loot/LootTable;)Lnet/minecraft/world/level/storage/loot/LootTable;", remap = false), require = 0)
    private LootTable legacyconnector$captureLootSource(HolderLookup.Provider provider, ResourceLocation id, LootTable table, Operation<LootTable> original) {
        LootPoolProvenance1122.capture(table);
        // after the handlers: a null entry one of them added would fail the validation of every table
        return org.kylepitcock.legacyconnector.v1_20_1.migrate.LootNullEntries1201.dropNullEntries(id, original.call(provider, id, table));
    }
}
