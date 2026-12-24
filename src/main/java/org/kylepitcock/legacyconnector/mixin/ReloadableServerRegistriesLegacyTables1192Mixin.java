package org.kylepitcock.legacyconnector.mixin;

import com.google.gson.JsonElement;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.storage.loot.LootDataType;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyLootData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 1.19.2 mods hook the loot tables' JSON as {@code LootTables.apply} hands each table to its parser (a script mod's loot table events). 1.21.1 parses
 * the loot tables' JSON here, one type at a time; for the loot tables the layer runs that 1.19.2 step ({@link LegacyLootData#applyTables}) around
 * 1.21.1's own parser, so what the hooks do to the JSON is what 1.21.1 parses.
 */
@Mixin(ReloadableServerRegistries.class)
public abstract class ReloadableServerRegistriesLegacyTables1192Mixin {
    @Redirect(method = "lambda$scheduleElementParse$4", at = @At(value = "INVOKE", target = "Ljava/util/Map;forEach(Ljava/util/function/BiConsumer;)V"),
            require = 0)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void legacyconnector$legacyTableHooks(Map map, BiConsumer parse, LootDataType<?> type, ResourceManager resources, RegistryOps<?> ops) {
        if (type != LootDataType.TABLE) {
            map.forEach(parse);
            return;
        }
        try {
            LegacyLootData.applyTables((Map<ResourceLocation, JsonElement>) map, (BiConsumer<ResourceLocation, JsonElement>) parse, resources,
                    (RegistryOps<JsonElement>) ops);
        } catch (RuntimeException | LinkageError e) {
            // not parsed again: tables the hooks already passed on are registered, a second pass would register them twice
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Loot").warn("Legacy loot table hooks failed part way; tables after the failure are missing", e);
        }
    }
}
