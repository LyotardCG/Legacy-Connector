package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.core.Ids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod enchantments of 1.4.7 to 1.7.10 (numeric ids in {@code Enchantment.enchantmentsList}) as data-driven modern enchantments, as
 * {@code Enchantments1122} does for 1.12.2. 1.21 enchantments live in a data pack registry, so each mod enchantment is written as an
 * enchantment file of a modern id (mod namespace, its own name), its weight, levels, costs and translation key taken from the legacy object,
 * the items it applies to as an item tag (the legacy {@code canApply} over every item), and it joins the enchanting table, loot and trade tags.
 * That puts it in the creative tab's books and JEI, lets the table and loot offer it, and keeps it on the stack as a modern component;
 * {@link ItemBridge#syncEnchantments} and {@link ItemBridge#legacyEnchantments} translate between that component and the legacy
 * {@code ench} list (numeric id) the mod's own code reads.
 */
public final class Enchantments1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Enchantments1710");

    private static final Map<Integer, ResourceLocation> BY_ID = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Integer> BY_KEY = new ConcurrentHashMap<>();

    private Enchantments1710() {}

    /** An enchantment of the layer's own shim (vanilla's, at their 1.7.10 ids) rather than one a mod made. */
    private static boolean vanilla(Enchantment e) {
        return e.getClass().getName().startsWith("legacyconnector.");
    }

    /** The modern id of a mod enchantment (null for vanilla's, which {@code ItemBridge} maps itself). Stable once asked. */
    public static synchronized ResourceLocation modernId(Enchantment e) {
        if (e == null || vanilla(e)) return null;
        ResourceLocation known = BY_ID.get(e.effectId);
        if (known != null) return known;
        String namespace = "legacy";
        try {
            var owner = BlockBridge.implicitOwner(e);
            if (owner != null && owner.legacyId != null) namespace = Ids.modernModId(owner.legacyId);
        } catch (RuntimeException | LinkageError ex) {
            // no owner: the shared namespace
        }
        String path = null;
        try {
            String name = e.getName();
            if (name != null) {
                path = name.startsWith("enchantment.") ? name.substring("enchantment.".length()) : name;
                path = Ids.normalizePath(path).replace('/', '_');
            }
        } catch (RuntimeException | LinkageError ex) {
            // falls back to the id below
        }
        if (path == null || path.isEmpty() || path.equals("null")) path = "enchantment_" + e.effectId;
        ResourceLocation id = ResourceLocation.tryBuild(namespace, path);
        if (id == null || BY_KEY.containsKey(id)) id = ResourceLocation.tryBuild(namespace, path + "_" + e.effectId);
        if (id == null) id = new ResourceLocation("legacy", "enchantment_" + e.effectId);
        BY_ID.put(e.effectId, id);
        BY_KEY.put(id, e.effectId);
        return id;
    }

    /** The legacy numeric id of a mod enchantment's modern id, or -1 when it is none of the mod enchantments. */
    public static int legacyId(ResourceLocation id) {
        if (id == null || "minecraft".equals(id.getNamespace())) return -1;
        if (!BY_KEY.containsKey(id)) {
            for (Enchantment e : Enchantment.enchantmentsList) modernId(e);
        }
        Integer legacy = BY_KEY.get(id);
        return legacy == null ? -1 : legacy;
    }

    /**
     * The name a mod enchantment gives itself at {@code level}: 1.4.7 to 1.7.10 tooltips asked {@code Enchantment.getTranslatedName(level)}, which mods
     * override to answer a fixed English name without a language entry. The modern tooltip asks {@code Enchantment.getFullname}, which only reads the
     * translation key, so such an enchantment showed its raw key. Null when the enchantment is not a mod's or does not override the method.
     */
    public static net.minecraft.network.chat.Component legacyName(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> holder, int level) {
        try {
            var key = holder.unwrapKey().orElse(null);
            if (key == null) return null;
            ResourceLocation id = key.location();
            int legacy = legacyId(id);
            if (legacy < 0 || legacy >= Enchantment.enchantmentsList.length) return null;
            Enchantment e = Enchantment.enchantmentsList[legacy];
            if (e == null || vanilla(e) || !overridesTranslatedName(e.getClass())) return null;
            String name = e.getTranslatedName(level);
            return name == null ? null : net.minecraft.network.chat.Component.literal(name);
        } catch (RuntimeException | LinkageError ex) {
            return null;
        }
    }

    private static boolean overridesTranslatedName(Class<?> c) {
        for (; c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            try {
                c.getDeclaredMethod("getTranslatedName", int.class);
                return true;
            } catch (NoSuchMethodException ex) {
                // keep walking up to the shim class
            }
        }
        return false;
    }

    public static void contribute(Map<String, Supplier<byte[]>> out) {
        Map<String, Set<String>> tags = new TreeMap<>();
        int n = 0;
        for (Enchantment enchantment : Enchantment.enchantmentsList) {
            ResourceLocation id = modernId(enchantment);
            if (id == null) continue;
            try {
                String itemsTag = id.getNamespace() + ":enchantable/" + id.getPath();
                JsonObject tag = new JsonObject();
                JsonArray values = new JsonArray();
                for (String item : applicableItems(enchantment)) values.add(item);
                tag.add("values", values);
                put(out, "data/" + id.getNamespace() + "/tags/item/enchantable/" + id.getPath() + ".json", tag);
                put(out, "data/" + id.getNamespace() + "/enchantment/" + id.getPath() + ".json", json(enchantment, "#" + itemsTag));
                String key = id.toString();
                if (safe(enchantment::isAllowedOnBooks, true)) {
                    tags.computeIfAbsent("in_enchanting_table", k -> new LinkedHashSet<>()).add(key);
                    tags.computeIfAbsent("on_random_loot", k -> new LinkedHashSet<>()).add(key);
                    tags.computeIfAbsent("tradeable", k -> new LinkedHashSet<>()).add(key);
                }
                n++;
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Could not generate the enchantment {}: {}", id, e.toString());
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
        if (n > 0) LOG.info("1.4.7-1.7.10: generated {} mod enchantment(s)", n);
    }

    private static JsonObject json(Enchantment enchantment, String itemsTag) {
        JsonObject o = new JsonObject();
        JsonObject description = new JsonObject();
        String key = safe(enchantment::getName, null);
        description.addProperty("translate", key != null ? key : "enchantment." + modernId(enchantment).getPath());
        o.add("description", description);
        o.addProperty("supported_items", itemsTag);
        o.addProperty("weight", Math.max(1, Math.min(1024, safe(enchantment::getWeight, 1))));
        o.addProperty("max_level", Math.max(1, Math.min(255, safe(enchantment::getMaxLevel, 1))));
        o.add("min_cost", cost(enchantment, true));
        o.add("max_cost", cost(enchantment, false));
        o.addProperty("anvil_cost", 4);
        JsonArray slots = new JsonArray();
        slots.add("any");
        o.add("slots", slots);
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

    /** The modern ids of every item the enchantment applies to: the legacy canApply over the vanilla items and every legacy mod item. */
    private static Set<String> applicableItems(Enchantment enchantment) {
        Set<String> out = new TreeSet<>();
        for (net.minecraft.world.item.Item modern : BuiltInRegistries.ITEM) {
            var key = BuiltInRegistries.ITEM.getKey(modern);
            if (key == null || modern == net.minecraft.world.item.Items.AIR) continue;
            boolean ours = modern instanceof org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyItemHolder;
            if (!ours && !"minecraft".equals(key.getNamespace())) continue;
            boolean applies;
            try {
                var legacy = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(modern));
                applies = legacy != null && enchantment.canApply(legacy);
            } catch (RuntimeException | LinkageError e) {
                applies = false;
            }
            if (applies) out.add(key.toString());
        }
        return out;
    }

    private static <T> T safe(Supplier<T> s, T fallback) {
        try {
            T v = s.get();
            return v != null ? v : fallback;
        } catch (RuntimeException | LinkageError e) {
            return fallback;
        }
    }

    private static void put(Map<String, Supplier<byte[]>> out, String path, JsonObject json) {
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        out.put(path, () -> bytes);
    }
}
