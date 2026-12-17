package org.kylepitcock.legacyconnector.compat.thaumaturge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.server.packs.PackType;
import net.minecraft.core.registries.BuiltInRegistries;
import org.kylepitcock.legacyconnector.compat.thaumcraft.Tc4Aspects;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.RecipeBridge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionEnchantmentRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.crafting.ShapedArcaneRecipe;
import thaumcraft.api.crafting.ShapelessArcaneRecipe;

/**
 * What 1.7.10 add-ons registered through the Thaumcraft 4 API, as data pack content of Thaumaturge: arcane workbench (shaped and
 * shapeless), crucible and infusion altar recipes in Thaumaturge's own recipe types, and item aspects in its {@code base_aspects}
 * data map. Written when the data pack is generated (after the add-ons ran postInit). A recipe whose item or ore ingredient has no
 * modern form (Thaumcraft 4's own items, which Thaumaturge does not alias) is skipped and counted; the research key of a recipe is not
 * written, so the recipe is available from the start (add-on research does not exist in Thaumaturge's book).
 */
final class Tc4Recipes {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Thaumcraft4");

    private Tc4Recipes() {}

    /** Counts of the last generation, for the report: kind to {written, skipped}. */
    static final Map<String, int[]> COUNTS = new LinkedHashMap<>();

    static void contribute(PackType type, Map<String, Supplier<byte[]>> out) {
        if (type != PackType.SERVER_DATA || !(ThaumcraftApi.internalMethods instanceof NativeMethods1710)) return;
        synchronized (COUNTS) {
            COUNTS.clear();
            SKIPPED_INPUTS.clear();
            int n = 0;
            for (Object recipe : new ArrayList<>(ThaumcraftApi.getCraftingRecipes())) {
                JsonObject json = null;
                String kind = "other";
                try {
                    if (recipe instanceof ShapedArcaneRecipe r) {
                        kind = "arcane";
                        json = shaped(r);
                    } else if (recipe instanceof ShapelessArcaneRecipe r) {
                        kind = "arcane";
                        json = shapeless(r);
                    } else if (recipe instanceof CrucibleRecipe r) {
                        kind = "crucible";
                        json = crucible(r);
                    } else if (recipe instanceof InfusionRecipe r) {
                        kind = "infusion";
                        json = infusion(r);
                    } else if (recipe instanceof InfusionEnchantmentRecipe) {
                        kind = "infusion enchantment";
                    }
                } catch (RuntimeException | LinkageError e) {
                    LOG.debug("Thaumcraft 4 {} recipe skipped: {}", kind, e.toString());
                }
                int[] count = COUNTS.computeIfAbsent(kind, k -> new int[2]);
                if (json == null) {
                    count[1]++;
                    continue;
                }
                count[0]++;
                byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
                out.put("data/legacyconnector/recipe/thaumcraft4/" + kind.replace(' ', '_') + "_" + (n++) + ".json", () -> bytes);
            }
            itemAspects(out);
        }
        LOG.info("Thaumcraft 4 add-on recipes for Thaumaturge (written/skipped): {}", describe());
        SKIPPED_INPUTS.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(60)
                .forEach(e -> LOG.info("Thaumcraft 4 skipped recipe input x{}: {}", e.getValue(), e.getKey()));
    }

    /** Why recipes were skipped: the input that had no Thaumaturge counterpart, ranked in the log. */
    private static final Map<String, Integer> SKIPPED_INPUTS = new LinkedHashMap<>();

    private static JsonElement ingredient(Object in) {
        JsonElement j = RecipeBridge.ingredientJson(in);
        if (j == null) j = viaRoles(in);
        if (j == null) {
            String what;
            if (in instanceof ItemStack st && st.getItem() != null) {
                String field = Tc4Roles.NAMES.get(st.getItem());
                what = (field != null ? field : st.getItem().getClass().getSimpleName()) + " @" + st.getItemDamage();
            } else if (in instanceof java.util.List<?> l) what = "list of " + l.size() + (l.isEmpty() ? " (an ore name nothing is registered under)" : " e.g. " + l.get(0));
            else what = String.valueOf(in);
            SKIPPED_INPUTS.merge(what, 1, Integer::sum);
        }
        return j;
    }

    /** A stack of a stand-in that keeps its own class (itemResource and the like): the Thaumaturge item the role table gives for its damage. */
    private static JsonElement viaRoles(Object in) {
        if (in instanceof java.util.List<?> l) {
            for (Object o : l) {
                JsonElement e = o == null ? null : viaRoles(o);
                if (e != null) return e;
            }
            return null;
        }
        if (!(in instanceof ItemStack st) || st.getItem() == null) return null;
        var items = Tc4Roles.OWN.get(st.getItem());
        int meta = st.getItemDamage();
        net.minecraft.world.item.Item mapped = null;
        if (items != null && meta >= 0 && meta < items.length) mapped = items[meta];
        if (mapped == null && items != null && meta == 32767) {
            // any damage value: the first subtype stands for it
            for (var i : items) if (i != null) { mapped = i; break; }
        }
        if (mapped == null) return null;
        JsonObject o = new JsonObject();
        o.addProperty("item", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(mapped).toString());
        return o;
    }

    static String describe() {
        StringBuilder sb = new StringBuilder();
        COUNTS.forEach((k, v) -> sb.append(k).append(' ').append(v[0]).append('/').append(v[1]).append("; "));
        return sb.length() == 0 ? "none registered" : sb.toString();
    }

    // ---- recipes -----------------------------------------------------------------------------------------------------------------

    private static JsonObject shaped(ShapedArcaneRecipe r) {
        Object[] input = r.input;
        if (input == null || r.width <= 0 || r.height <= 0) return null;
        Map<String, JsonElement> key = new LinkedHashMap<>();
        List<String> pattern = new ArrayList<>();
        Map<String, Character> seen = new LinkedHashMap<>();
        char next = 'A';
        for (int y = 0; y < r.height; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < r.width; x++) {
                Object in = input[y * r.width + x];
                if (in == null) {
                    row.append(' ');
                    continue;
                }
                JsonElement ing = ingredient(in);
                if (ing == null) return null;
                String id = ing.toString();
                Character c = seen.get(id);
                if (c == null) {
                    c = next++;
                    seen.put(id, c);
                    key.put(String.valueOf(c), ing);
                }
                row.append(c);
            }
            pattern.add(row.toString());
        }
        JsonObject o = arcane("thaumaturge:arcane_workbench_shaped", r.aspects, r.output);
        JsonArray rows = new JsonArray();
        pattern.forEach(rows::add);
        o.add("pattern", rows);
        JsonObject keys = new JsonObject();
        key.forEach(keys::add);
        o.add("key", keys);
        return o;
    }

    private static JsonObject shapeless(ShapelessArcaneRecipe r) {
        JsonArray ingredients = new JsonArray();
        for (Object in : r.getInput()) {
            JsonElement ing = ingredient(in);
            if (ing == null) return null;
            ingredients.add(ing);
        }
        JsonObject o = arcane("thaumaturge:arcane_workbench_shapeless", r.aspects, r.getRecipeOutput());
        o.add("ingredients", ingredients);
        return o;
    }

    /** The shared part: result, vis and no crystals. TC4 priced a recipe in primal vis; Thaumaturge has one vis total, so the amounts add up. */
    private static JsonObject arcane(String type, AspectList cost, ItemStack output) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.add("crystals", new JsonArray());
        int vis = 0;
        if (cost != null) for (Aspect a : cost.getAspects()) vis += cost.getAmount(a);
        o.addProperty("vis", Math.max(1, vis));
        o.add("result", RecipeBridge.resultJson(output));
        return o;
    }

    private static JsonObject crucible(CrucibleRecipe r) {
        JsonArray aspects = aspects(r.aspects);
        if (aspects.isEmpty()) return null;
        JsonElement catalyst = ingredient(r.catalyst);
        if (catalyst == null) return null;
        JsonObject o = new JsonObject();
        o.addProperty("type", "thaumaturge:crucible");
        o.add("aspects", aspects);
        o.add("catalyst", catalyst);
        o.add("result", RecipeBridge.resultJson(r.getRecipeOutput()));
        return o;
    }

    private static JsonObject infusion(InfusionRecipe r) {
        Object result = r.getRecipeOutput();
        if (!(result instanceof ItemStack stack)) return null; // an NBT patch of the catalyst: no counterpart
        JsonArray aspects = aspects(r.getAspects());
        JsonElement catalyst = ingredient(r.getRecipeInput());
        if (aspects.isEmpty() || catalyst == null) return null;
        JsonArray components = new JsonArray();
        for (ItemStack component : r.getComponents()) {
            JsonElement ing = ingredient(component);
            if (ing == null) return null;
            components.add(ing);
        }
        JsonObject o = new JsonObject();
        o.addProperty("type", "thaumaturge:infusion");
        o.add("aspects", aspects);
        o.add("catalyst", catalyst);
        o.add("components", components);
        o.addProperty("instability", Math.max(0, r.getInstability()));
        o.add("result", RecipeBridge.resultJson(stack));
        return o;
    }

    static JsonArray aspects(AspectList list) {
        Map<String, Integer> merged = new LinkedHashMap<>();
        if (list != null) for (Aspect a : list.getAspects()) if (a != null) Tc4Aspects.add(merged, a.getTag(), list.getAmount(a));
        JsonArray out = new JsonArray();
        merged.forEach((id, amount) -> {
            JsonObject e = new JsonObject();
            e.addProperty("aspect", id);
            e.addProperty("amount", amount);
            out.add(e);
        });
        return out;
    }

    // ---- item aspects ------------------------------------------------------------------------------------------------------------

    /** {@code registerObjectTag} of add-ons for the items they added: Thaumaturge's {@code base_aspects} data map. */
    private static void itemAspects(Map<String, Supplier<byte[]>> out) {
        JsonObject values = new JsonObject();
        int written = 0, skipped = 0;
        for (var e : ThaumcraftApi.objectTags.entrySet()) {
            List<?> key = e.getKey();
            if (key.size() != 2 || !(key.get(0) instanceof legacyconnector.v1_7_10.net.minecraft.item.Item item) || !(key.get(1) instanceof Integer meta)) {
                skipped++;
                continue;
            }
            String id;
            try {
                var modern = ItemStack.mcc$toModern(new ItemStack(item, 1, meta == 32767 ? 0 : meta));
                id = modern.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(modern.getItem()).toString();
            } catch (RuntimeException | LinkageError ex) {
                id = null;
            }
            JsonArray aspects = aspects(e.getValue());
            if (id == null || id.startsWith("thaumaturge:") || aspects.isEmpty()) {
                skipped++;
                continue;
            }
            values.add(id, aspects);
            written++;
        }
        if (written > 0) {
            JsonObject root = new JsonObject();
            root.add("values", values);
            byte[] bytes = root.toString().getBytes(StandardCharsets.UTF_8);
            out.put("data/thaumaturge/data_maps/item/base_aspects.json", () -> bytes);
        }
        COUNTS.put("item aspects", new int[] {written, skipped});
    }
}
