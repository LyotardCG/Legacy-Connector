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
            // Forge 1.20.1 fires LootTableLoadEvent outside ForgeHooks.loadLootTable: capture the decoded table in this frame
            if (table && result.isPresent() && result.get() instanceof net.minecraft.world.level.storage.loot.LootTable t) LootPoolProvenance1122.capture(t);
            LootPoolProvenance1122.checkHook(table, result);
            return result;
        } finally {
            LootPoolProvenance1122.exit();
        }
    }
}
