package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.data.CompatEnchantments;

/**
 * The lowest level of a legacy enchantment ({@code getMinLevel}) and {@code isAllowedOnBooks} reach the 1.21.1 entry (#717: Supreme Protection is 10 to 10,
 * the entry said 1 to 10; an enchantment not allowed on books was not offered on items either).
 */
class EnchantmentExtrasTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    private static JsonObject generated(String name, int min, int max) {
        return parse(generate(name, min, max, true), "data/minleveltest/enchantment/" + name + ".json");
    }

    private static JsonObject parse(HashMap<String, Supplier<byte[]>> pack, String path) {
        return JsonParser.parseString(new String(pack.get(path).get(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static HashMap<String, Supplier<byte[]>> generate(String name, int min, int max, boolean books) {
        Enchantment e = new Enchantment(Enchantment.Rarity.COMMON, EnumEnchantmentType.WEAPON, new EntityEquipmentSlot[] {EntityEquipmentSlot.MAINHAND}) {
            @Override
            public int getMinLevel() {
                return min;
            }

            @Override
            public int getMaxLevel() {
                return max;
            }

            @Override
            public boolean isAllowedOnBooks() {
                return books;
            }
        };
        e.setRegistryName(new ResourceLocation("minleveltest", name));
        Registries1122.ENCHANTMENTS.register(e);
        var out = new HashMap<String, Supplier<byte[]>>();
        Enchantments1122.contribute(out);
        return out;
    }

    @Test
    void theGeneratedEntryStatesItOnlyAboveOne() {
        assertEquals(10, generated("high", 10, 10).getAsJsonObject("effects").get("legacyconnector:min_level").getAsInt());
        assertFalse(generated("plain", 1, 5).has("effects"));
        assertEquals(4, generated("odd", 9, 4).getAsJsonObject("effects").get("legacyconnector:min_level").getAsInt(), "never above the highest level");
    }

    @Test
    void oneNotAllowedOnBooksStaysOnTheTablesList() {
        // the table offers it for some item: the rules are asked for every item 1.12.2 has, which the constants register
        assertNotNull(legacyconnector.v1_12_2.net.minecraft.init.Items.DIAMOND_SWORD);
        var pack = generate("no_books", 1, 3, false);
        assertTrue(parse(pack, "data/minleveltest/enchantment/no_books.json").getAsJsonObject("effects").has("legacyconnector:not_on_books"));
        assertTrue(parse(pack, "data/minecraft/tags/enchantment/in_enchanting_table.json").toString().contains("minleveltest:no_books"));
        var loot = pack.get("data/minecraft/tags/enchantment/on_random_loot.json");
        assertFalse(loot != null && new String(loot.get(), StandardCharsets.UTF_8).contains("minleveltest:no_books"));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void theGameReadsItBack() {
        var registry = (MappedRegistry<DataComponentType<?>>) (Registry) BuiltInRegistries.ENCHANTMENT_EFFECT_COMPONENT_TYPE;
        registry.unfreeze();
        Registry.register(registry, CompatEnchantments.MIN_LEVEL.getId(), DataComponentType.<Integer>builder().persistent(net.minecraft.util.ExtraCodecs.POSITIVE_INT).build());
        Registry.register(registry, CompatEnchantments.NOT_ON_BOOKS.getId(),
                DataComponentType.<net.minecraft.util.Unit>builder().persistent(net.minecraft.util.Unit.CODEC).build());
        registry.freeze();
        var json = new JsonObject();
        CompatEnchantments.writeMinLevel(json, 10, 10);
        CompatEnchantments.writeNotOnBooks(json);
        var effects = EnchantmentEffectComponents.CODEC.parse(JsonOps.INSTANCE, json.get("effects")).getOrThrow();
        var definition = net.minecraft.world.item.enchantment.Enchantment.definition(HolderSet.empty(), 1, 10,
                net.minecraft.world.item.enchantment.Enchantment.constantCost(1), net.minecraft.world.item.enchantment.Enchantment.constantCost(2), 1);
        var high = new net.minecraft.world.item.enchantment.Enchantment(Component.empty(), definition, HolderSet.empty(), effects);
        assertEquals(10, CompatEnchantments.minLevel(high, 1));
        assertTrue(CompatEnchantments.notOnBooks(high));
        assertEquals(1, CompatEnchantments.minLevel(new net.minecraft.world.item.enchantment.Enchantment(Component.empty(), definition, HolderSet.empty(),
                net.minecraft.core.component.DataComponentMap.EMPTY), 1));
    }

    /** The mixin names the command's lambdas: exactly one of the two reads the typed level. */
    @Test
    void theCommandReadsTheLevelInTheLambdaTheMixinNames() throws Exception {
        var node = new org.objectweb.asm.tree.ClassNode();
        try (var in = net.minecraft.server.commands.EnchantCommand.class.getResourceAsStream("EnchantCommand.class")) {
            new org.objectweb.asm.ClassReader(in).accept(node, 0);
        }
        int reads = 0;
        for (var m : node.methods) {
            if (!m.name.equals("lambda$register$5") && !m.name.equals("lambda$register$6")) continue;
            for (var i : m.instructions) if (i instanceof org.objectweb.asm.tree.MethodInsnNode c && c.name.equals("getInteger")) reads++;
        }
        assertEquals(1, reads);
    }
}
