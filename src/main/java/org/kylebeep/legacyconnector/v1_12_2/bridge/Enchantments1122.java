package org.kylebeep.legacyconnector.v1_12_2.bridge;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.core.Ids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.12.2 mod enchantments -> data-driven modern enchantments. 1.21 enchantments live in a data pack registry, so each mod enchantment is
 * written as an enchantment file of its modern id (its weight, levels, costs, slots and translation key from the legacy object), the items
 * it applies to as an item tag (the legacy {@code canApply} over every item; the enchanting table's items as {@code primary_items} when
 * {@code canApplyAtEnchantingTable} answers differently), and it joins the enchanting-table, loot and treasure tags as
 * the legacy flags say. That gives the enchantment its enchanted books (creative tab, loot, villagers) and lets it be put on items; the
 * legacy code reads its level back through {@code EnchantmentHelper}.
 */
public final class Enchantments1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Enchantments1122");

    private Enchantments1122() {}

    /** The modern id of a legacy enchantment's registry name (vanilla ones keep theirs). */
    public static ResourceLocation modernId(legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name) {
        if (name == null) return null;
        return ResourceLocation.tryBuild(Ids.modernModId(name.getNamespace()), Ids.normalizePath(name.getPath()));
    }

    /** The modern id of an enchantment, vanilla's included (sweeping was renamed); null for one never registered. */
    public static ResourceLocation modernId(Enchantment enchantment) {
        var name = enchantment == null ? null : enchantment.getRegistryName();
        if (name == null) return null;
        return "minecraft:sweeping".equals(name.toString()) ? new ResourceLocation("sweeping_edge") : modernId(name);
    }

    /** The 1.12 enchantment of a modern id, or null. */
    public static Enchantment legacy(ResourceLocation id) {
        if (id == null) return null;
        Enchantment.getEnchantmentByID(0); // vanilla constants registered
        for (Enchantment e : Enchantment.REGISTRY) if (id.equals(modernId(e))) return e;
        return null;
    }

    /** The enchantment of an {@code ench} or {@code StoredEnchantments} entry: a number as 1.12 wrote it, or the modern name. */
    public static Enchantment ofEntry(net.minecraft.nbt.CompoundTag entry) {
        return entry.contains("id", 8) ? legacy(ResourceLocation.tryParse(entry.getString("id"))) : Enchantment.getEnchantmentByID(entry.getShort("id"));
    }

    /**
     * 1.12 kept enchantments as numbers, in {@code ench} or a book's {@code StoredEnchantments}; 1.20.1 reads names, in {@code Enchantments} or the same
     * book list. Mirrors ench onto Enchantments (entries ench does not name stay) and names the book's, in place.
     */
    public static void toModern(net.minecraft.nbt.CompoundTag tag) {
        for (net.minecraft.nbt.Tag t : tag.getList("StoredEnchantments", 10)) {
            var entry = (net.minecraft.nbt.CompoundTag) t;
            ResourceLocation id = entry.contains("id", 99) ? modernId(ofEntry(entry)) : null;
            if (id != null && BuiltInRegistries.ENCHANTMENT.containsKey(id)) entry.putString("id", id.toString());
        }
        if (!tag.contains("ench", 9)) return;
        // shortcut: an enchantment legacy code removes from ench stays in Enchantments; track removals if a mod strips enchantments
        var merged = new java.util.LinkedHashMap<String, Integer>();
        for (net.minecraft.nbt.Tag t : tag.getList("Enchantments", 10)) {
            var c = (net.minecraft.nbt.CompoundTag) t;
            merged.put(c.getString("id"), (int) c.getShort("lvl"));
        }
        for (net.minecraft.nbt.Tag t : tag.getList("ench", 10)) {
            var c = (net.minecraft.nbt.CompoundTag) t;
            ResourceLocation id = modernId(ofEntry(c));
            if (id != null && BuiltInRegistries.ENCHANTMENT.containsKey(id)) merged.put(id.toString(), Math.max(1, (int) c.getShort("lvl")));
        }
        var out = new net.minecraft.nbt.ListTag();
        merged.forEach((id, lvl) -> out.add(net.minecraft.world.item.enchantment.EnchantmentHelper.storeEnchantment(new ResourceLocation(id), lvl)));
        if (!out.isEmpty() && !out.equals(tag.get("Enchantments"))) tag.put("Enchantments", out);
    }

    public static void contribute(Map<String, Supplier<byte[]>> out) {
        Map<String, Set<String>> tags = new TreeMap<>();
        int n = 0;
        for (Enchantment enchantment : Registries1122.ENCHANTMENTS.getValues()) {
            var name = enchantment == null ? null : enchantment.getRegistryName();
            if (name == null || "minecraft".equals(name.getNamespace())) continue;
            ResourceLocation id = modernId(name);
            if (id == null) continue;
            try {
                String itemsTag = id.getNamespace() + ":enchantable/" + id.getPath();
                Set<String> table = items(enchantment::canApplyAtEnchantingTable);
                Set<String> items = items(enchantment::canApply);
                items.addAll(table); // 1.21.1 enchants no item outside supported_items, 1.12 asked the table's rule alone
                put(out, "data/" + id.getNamespace() + "/tags/item/enchantable/" + id.getPath() + ".json", itemTag(items));
                JsonObject definition = json(enchantment, "#" + itemsTag);
                if (!table.equals(items)) {
                    String tableTag = id.getNamespace() + ":enchantable/table/" + id.getPath();
                    put(out, "data/" + id.getNamespace() + "/tags/item/enchantable/table/" + id.getPath() + ".json", itemTag(table));
                    definition.addProperty("primary_items", "#" + tableTag);
                }
                org.kylebeep.legacyconnector.core.data.CompatEnchantments.writeExclusive(definition, excluded(enchantment));
                boolean books = safe(enchantment::isAllowedOnBooks, true);
                if (!books) org.kylebeep.legacyconnector.core.data.CompatEnchantments.writeNotOnBooks(definition);
                put(out, "data/" + id.getNamespace() + "/enchantment/" + id.getPath() + ".json", definition);
                String key = id.toString();
                boolean treasure = safe(enchantment::isTreasureEnchantment, false);
                if (treasure) tags.computeIfAbsent("treasure", k -> new LinkedHashSet<>()).add(key);
                else if (books || !table.isEmpty()) tags.computeIfAbsent("in_enchanting_table", k -> new LinkedHashSet<>()).add(key);
                if (books) {
                    tags.computeIfAbsent("on_random_loot", k -> new LinkedHashSet<>()).add(key);
                    tags.computeIfAbsent("tradeable", k -> new LinkedHashSet<>()).add(key);
                }
                if (safe(enchantment::isCurse, false)) tags.computeIfAbsent("curse", k -> new LinkedHashSet<>()).add(key);
                n++;
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Could not generate the enchantment {}: {}", name, e.toString());
            }
        }
        for (var e : tags.entrySet()) {
            JsonObject tag = new JsonObject();
            tag.addProperty("replace", false);
            JsonArray values = new JsonArray();
            for (String v : e.getValue()) values.add(v);
            tag.add("values", values);
            put(out, "data/minecraft/tags/enchantment/" + e.getKey() + ".json", tag);
        }
        if (n > 0) LOG.info("1.12.2: generated {} mod enchantment(s)", n);
    }

    /** The modern ids of the registered enchantments (vanilla's and mods') that may not be on one item with this one. */
    private static Set<String> excluded(Enchantment enchantment) {
        Set<String> out = new java.util.TreeSet<>();
        Enchantment.getEnchantmentByLocation("minecraft:sharpness"); // vanilla's register when their holder class loads
        for (Enchantment other : Registries1122.ENCHANTMENTS.getValues()) {
            if (other == null || other == enchantment || other.getRegistryName() == null || safe(() -> enchantment.isCompatibleWith(other), true)) continue;
            ResourceLocation id = modernId(other.getRegistryName());
            if (id == null) continue;
            out.add(id.toString().equals("minecraft:sweeping") ? "minecraft:sweeping_edge" : id.toString());
        }
        return out;
    }

    private static JsonObject json(Enchantment enchantment, String itemsTag) {
        JsonObject o = new JsonObject();
        JsonObject description = new JsonObject();
        String key = safe(enchantment::getName, null);
        description.addProperty("translate", key != null ? key : "enchantment." + enchantment.getRegistryName().getPath());
        o.add("description", description);
        o.addProperty("supported_items", itemsTag);
        var rarity = enchantment.getRarity();
        o.addProperty("weight", Math.max(1, Math.min(1024, rarity == null ? 1 : rarity.getWeight())));
        int max = Math.max(1, Math.min(255, safe(enchantment::getMaxLevel, 1)));
        o.addProperty("max_level", max);
        o.add("min_cost", cost(enchantment, true));
        o.add("max_cost", cost(enchantment, false));
        o.addProperty("anvil_cost", rarity == null || rarity.ordinal() > legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.Rarity.VERY_RARE.ordinal() ? 4 : switch (rarity) {
            case COMMON -> 1;
            case UNCOMMON -> 2;
            case RARE -> 4;
            case VERY_RARE -> 8;
        });
        JsonArray slots = new JsonArray();
        EntityEquipmentSlot[] legacySlots = enchantment.mcc$slots();
        Set<String> names = new LinkedHashSet<>();
        if (legacySlots != null) for (EntityEquipmentSlot slot : legacySlots) if (slot != null) names.add(slot.getName());
        if (names.isEmpty()) names.add("any");
        for (String s : names) slots.add(s);
        o.add("slots", slots);
        org.kylebeep.legacyconnector.core.data.CompatEnchantments.writeMinLevel(o, safe(enchantment::getMinLevel, 1), max);
        return o;
    }

    /** A legacy cost curve as the modern linear one: the cost at level 1 and the step from level 1 to 2. */
    private static JsonObject cost(Enchantment enchantment, boolean min) {
        int one = safeCost(enchantment, min, 1);
        int two = safeCost(enchantment, min, 2);
        JsonObject o = new JsonObject();
        o.addProperty("base", one);
        o.addProperty("per_level_above_first", two - one);
        return o;
    }

    private static int safeCost(Enchantment enchantment, boolean min, int level) {
        try {
            return min ? enchantment.getMinEnchantability(level) : enchantment.getMaxEnchantability(level);
        } catch (RuntimeException | LinkageError e) {
            return min ? 1 + 10 * (level - 1) : 21 + 10 * (level - 1);
        }
    }

    private static JsonObject itemTag(Set<String> items) {
        JsonObject tag = new JsonObject();
        JsonArray values = new JsonArray();
        for (String item : items) values.add(item);
        tag.add("values", values);
        return tag;
    }

    /** The modern ids of every item whose stack passes one of the enchantment's rules (each subtype item of a legacy item with subtypes). */
    private static Set<String> items(java.util.function.Predicate<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> rule) {
        Set<String> out = new java.util.TreeSet<>();
        for (Item item : Registries1122.ITEMS.getValues()) {
            if (item == null) continue;
            boolean applies;
            try {
                applies = rule.test(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(item));
            } catch (RuntimeException | LinkageError e) {
                applies = false;
            }
            if (!applies) continue;
            var variants = ItemBridge1122.variants(item);
            if (variants != null && !variants.isEmpty()) {
                for (var modern : variants.values()) add(out, modern);
            } else if (item.mcc$modern instanceof net.minecraft.world.item.Item modern) {
                add(out, modern);
            }
        }
        return out;
    }

    private static void add(Set<String> out, net.minecraft.world.item.Item modern) {
        if (modern == null || modern == net.minecraft.world.item.Items.AIR) return;
        var key = BuiltInRegistries.ITEM.getKey(modern);
        if (key != null) out.add(key.toString());
    }

    private static <T> T safe(Supplier<T> s, T fallback) {
        try {
            T v = s.get();
            return v != null ? v : fallback;
        } catch (RuntimeException | LinkageError e) {
            return fallback;
        }
    }

    /**
     * The extra melee damage of the weapon's mod enchantments against the target ({@code Enchantment.calcDamageByCreature}): 1.12 added it to a player's
     * and a mob's own hit, not to projectiles. Vanilla's enchantments are left out, 1.21.1 adds theirs from their data.
     */
    public static float meleeBonus(net.minecraft.world.item.ItemStack tool, net.minecraft.world.entity.Entity target) {
        float bonus = 0.0F;
        legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute kind = null;
        for (var e : tool.getTagEnchantments().entrySet()) {
            var key = e.getKey().unwrapKey().orElse(null);
            if (key == null || "minecraft".equals(key.location().getNamespace())) continue;
            try {
                Enchantment legacy = org.kylebeep.legacyconnector.v1_12_2.adapter.ItemCallbacks1122.legacyEnchantment(e.getKey());
                if (legacy == null) continue;
                if (kind == null) {
                    kind = EntityBridge1122.wrap(target) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living ? living.getCreatureAttribute()
                            : legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.UNDEFINED;
                }
                bonus += legacy.calcDamageByCreature(e.getIntValue(), kind);
            } catch (RuntimeException | LinkageError ex) {
                if (FAILED.add(key.location())) LOG.warn("{} failed while adding its melee damage: {}", key.location(), ex.toString());
            }
        }
        return bonus;
    }

    /** The protection points of the mod enchantments on the entity's armour ({@code Enchantment.calcModifierDamage}), through the shim's helper. */
    public static float protection(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.damagesource.DamageSource source) {
        java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> armour = new java.util.ArrayList<>(4);
        for (var stack : entity.getArmorSlots()) if (!stack.isEmpty() && !stack.getTagEnchantments().isEmpty()) armour.add(Stacks1122.view(stack));
        if (armour.isEmpty()) return 0.0F;
        try {
            return protection(armour, legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(source));
        } catch (RuntimeException | LinkageError ex) {
            failed("protection", ex);
            return 0.0F;
        }
    }

    static int protection(java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> armour, legacyconnector.v1_12_2.net.minecraft.util.DamageSource source) {
        int[] points = new int[1];
        org.kylebeep.legacyconnector.core.EnchantmentCalls.run(armour,
                () -> points[0] = legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.getEnchantmentModifierDamage(armour, source));
        return points[0];
    }

    /** What the mod enchantments of both sides do after a hit: the hurt entity's {@code onUserHurt}, then the attacker's {@code onEntityDamaged}. */
    public static void afterHit(net.minecraft.world.entity.Entity target, net.minecraft.world.entity.LivingEntity attacker, boolean askHurt, boolean askAttacker) {
        try {
            if (EntityBridge1122.wrap(attacker) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase by) afterHit(EntityBridge1122.wrap(target), by, askHurt, askAttacker);
        } catch (RuntimeException | LinkageError ex) {
            failed("after-hit effects", ex);
        } finally {
            Stacks1122.flushViews();
        }
    }

    static void afterHit(legacyconnector.v1_12_2.net.minecraft.entity.Entity target, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase attacker) {
        afterHit(target, attacker, true, true);
    }

    private static void afterHit(legacyconnector.v1_12_2.net.minecraft.entity.Entity target, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase attacker, boolean askHurt,
            boolean askAttacker) {
        if (askHurt && target instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase hurt) {
            org.kylebeep.legacyconnector.core.EnchantmentCalls.run(hurt,
                    () -> legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.applyThornEnchantments(hurt, attacker));
        }
        if (askAttacker) org.kylebeep.legacyconnector.core.EnchantmentCalls.run(attacker,
                () -> legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.applyArthropodEnchantments(attacker, target));
    }

    /** One enchantment's hook in the engine's call: vanilla's have their data effects, and a failure is told once and stays with that enchantment. */
    public static void engineCall(Enchantment enchantment, Runnable hook) {
        var name = enchantment.getRegistryName();
        if (name == null || "minecraft".equals(name.getNamespace())) return;
        try {
            hook.run();
        } catch (RuntimeException | LinkageError ex) {
            failed(name.toString(), ex);
        }
    }

    /** Whether the enchantment is a 1.8.9 mod's: that version still rolled the protection points. */
    public static boolean rolledProtection(Enchantment enchantment) {
        return org.kylebeep.legacyconnector.util.LegacyCallers.sourceVersion(enchantment.getClass()).startsWith("1.8");
    }

    private static final Set<String> FAILED_CALLS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void failed(String what, Throwable ex) {
        if (FAILED_CALLS.add(what)) LOG.warn("a mod enchantment's combat hook failed ({}): {}", what, ex.toString());
    }

    private static final Set<ResourceLocation> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void put(Map<String, Supplier<byte[]>> out, String path, JsonObject json) {
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        out.put(path, () -> bytes);
    }
}
