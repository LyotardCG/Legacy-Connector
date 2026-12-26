package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandomChestContent;
import legacyconnector.v1_12_2.net.minecraftforge.common.ChestGenHooks;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.LootTableLoadEvent;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.8.9 mods add their items to structure chests through {@code ChestGenHooks.addItem}, as 1.7.10 mods do: each category becomes an extra pool on the
 * modern loot table of the structure, with the rolls 1.8.9 would have given the entries next to vanilla's (see {@code ChestLootBridge1710}).
 */
public final class ChestLoot189 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ChestLoot");
    private static final double ASSUMED_VANILLA_WEIGHT = 100.0D;
    /** Set when a mod first touches {@code ChestGenHooks}: without one, none of the 1.12.2 shim is loaded for a loot table. */
    private static volatile boolean used;

    /** Category to loot table; the names are the constants of {@code ChestGenHooks}, spelled out so that reading the map loads no shim class. */
    private static final Map<String, String> TABLES = Map.ofEntries(
            Map.entry("dungeonChest", "minecraft:chests/simple_dungeon"),
            Map.entry("mineshaftCorridor", "minecraft:chests/abandoned_mineshaft"),
            Map.entry("pyramidDesertyChest", "minecraft:chests/desert_pyramid"),
            Map.entry("pyramidJungleChest", "minecraft:chests/jungle_temple"),
            Map.entry("pyramidJungleDispenser", "minecraft:chests/jungle_temple_dispenser"),
            Map.entry("strongholdCorridor", "minecraft:chests/stronghold_corridor"),
            Map.entry("strongholdLibrary", "minecraft:chests/stronghold_library"),
            Map.entry("strongholdCrossing", "minecraft:chests/stronghold_crossing"),
            Map.entry("villageBlacksmith", "minecraft:chests/village/village_weaponsmith"),
            Map.entry("bonusChest", "minecraft:chests/spawn_bonus_chest"),
            Map.entry("netherFortress", "minecraft:chests/nether_bridge"));

    private ChestLoot189() {}

    public static void used() {
        used = true;
    }

    /** The modern loot table of a chest category, or null (mod categories; the jungle dispenser is not a chest). */
    public static String tableFor(String category) {
        return category == null || category.equals("pyramidJungleDispenser") ? null : TABLES.get(category);
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener((LootTableLoadEvent e) -> {
            if (!used) return;
            String name = e.getName().toString();
            for (var entry : TABLES.entrySet()) {
                if (!name.equals(entry.getValue())) continue;
                try {
                    LootPool pool = pool(entry.getKey());
                    if (pool != null) e.getTable().addPool(pool);
                } catch (RuntimeException | LinkageError ex) {
                    LOG.warn("Could not add the 1.8.9 loot of {} to {}: {}", entry.getKey(), name, ex.toString());
                }
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> LootItemConditionalFunction.Builder<?> component(DataComponentType<T> type, Object value) {
        return SetComponentsFunction.setComponent(type, (T) value);
    }

    private static LootPool pool(String category) {
        ChestGenHooks info = ChestGenHooks.mcc$existing(category);
        if (info == null) return null;
        LootPool.Builder builder = LootPool.lootPool();
        double weight = 0;
        int added = 0;
        for (WeightedRandomChestContent c : info.mcc$contents()) {
            if (c == null || c.theItemId == null) continue;
            var stack = Stacks1122.toModern(c.theItemId);
            if (stack.isEmpty()) continue;
            int min = Math.max(1, c.minStackSize);
            var item = LootItem.lootTableItem(stack.getItem()).setWeight(Math.max(1, c.itemWeight))
                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, Math.max(min, c.maxStackSize))));
            // the stack's data (NBT, damage) comes with it
            for (var component : stack.getComponentsPatch().entrySet()) {
                if (component.getValue().isPresent()) item.apply(component(component.getKey(), component.getValue().get()));
            }
            builder.add(item);
            weight += Math.max(1, c.itemWeight);
            added++;
        }
        if (added == 0) return null;
        float expected = (float) ((info.getMin() + info.getMax()) / 2.0D * weight / (weight + ASSUMED_VANILLA_WEIGHT));
        LOG.info("1.8.9 loot for {}: {} entries, about {} rolls", category, added, expected);
        return builder.name("legacyconnector:legacy_chest_loot_189").setRolls(UniformGenerator.between(0.0F, Math.max(1.0F, expected * 2.0F))).build();
    }
}
