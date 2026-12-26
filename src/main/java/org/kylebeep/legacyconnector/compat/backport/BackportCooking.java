package org.kylebeep.legacyconnector.compat.backport;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/**
 * What a back-port mod's smoker and blast furnace cook, for the game's, which stand in for them: the entries mods and scripts put into their lists, and the
 * furnace recipes of other mods that the mod's own rule takes over (foods; ores and what melts to ingots). Both take 100 ticks, in the mod as in the game.
 */
public final class BackportCooking {
    private static final int ANY = Short.MAX_VALUE;

    /** Furnace recipe JSON of a legacy recipe; null when it cannot be expressed. */
    public interface Writer {
        JsonObject write(ItemStack input, ItemStack output, float xp);
    }

    /** One of the two blocks. */
    record Kind(Object recipes, String type, String folder) {
        boolean takes(ItemStack in, ItemStack out) {
            return Boolean.TRUE.equals(BackportHosted.call(recipes.getClass(), recipes, "canAdd", new Class<?>[] {ItemStack.class, ItemStack.class}, in, out));
        }

        boolean contains(String field, ItemStack in) {
            Object o = BackportHosted.field(recipes.getClass(), recipes, field);
            return o instanceof Map<?, ?> m ? m.containsKey(in) : o instanceof java.util.Collection<?> c && c.contains(in);
        }

        Map<?, ?> listed() {
            return BackportHosted.field(recipes.getClass(), recipes, "smeltingList") instanceof Map<?, ?> m ? m : Map.of();
        }
    }

    private final List<Kind> kinds;

    BackportCooking(List<Kind> kinds) {
        this.kinds = kinds;
    }

    private static List<Kind> kinds() {
        List<Kind> out = new ArrayList<>();
        if (!BackportSwitches.any()) return out;
        add(out, "enableSmoker", "recipes.SmokerRecipes", "minecraft:smoking", "smoking");
        add(out, "enableBlastFurnace", "recipes.BlastFurnaceRecipes", "minecraft:blasting", "blasting");
        return out;
    }

    private static void add(List<Kind> out, String name, String type, String recipeType, String folder) {
        if (!BackportSwitches.replaced(BackportHosted.MOD, name) || BackportSwitches.offBefore(BackportHosted.MOD, name)) return;
        Class<?> c = BackportHosted.type(type);
        Object recipes = c == null ? null : BackportHosted.call(c, null, "smelting", new Class<?>[0]);
        if (recipes != null) out.add(new Kind(recipes, recipeType, folder));
    }

    /** The two lists as they are now, or null when the mod's blocks are not replaced. */
    public static BackportCooking open() {
        List<Kind> kinds = kinds();
        return kinds.isEmpty() ? null : new BackportCooking(kinds);
    }

    /** Changes when the lists did ({@code LegacyRecipeSync}). */
    public static long digest() {
        long h = 0;
        for (Kind k : kinds()) {
            for (Map.Entry<?, ?> e : new ArrayList<>(k.listed().entrySet())) {
                if (e.getKey() instanceof ItemStack in && e.getValue() instanceof ItemStack out && in.getItem() != null && out.getItem() != null) {
                    h += ((System.identityHashCode(in.getItem()) * 31L + in.getItemDamage()) * 31 + System.identityHashCode(out.getItem())) * 31 + out.getItemDamage();
                }
            }
            Object black = BackportHosted.field(k.recipes().getClass(), k.recipes(), "smeltingBlacklist");
            h = h * 31 + (black instanceof java.util.Collection<?> c ? c.size() : 0);
        }
        return h;
    }

    /**
     * A furnace recipe of {@code owner} was written as {@code recipe/<path>.json}: its smoker or blast furnace form too, when the mod's rule takes it.
     */
    public void furnace(Map<String, Supplier<byte[]>> out, String owner, String path, ItemStack input, ItemStack output, float xp, JsonObject json, Writer writer) {
        // the back-port mod's recipes between the game's own items are the game's own recipes
        if (owner.equals(BackportHosted.MOD) && names(json.get("ingredient")) && names(json.get("result"))) return;
        for (Kind k : kinds) {
            List<Integer> metas = input.getItemDamage() == ANY ? BackportLists.metas(input.getItem(), ANY) : List.of(input.getItemDamage());
            List<ItemStack> taken = new ArrayList<>();
            for (int m : metas) {
                ItemStack in = new ItemStack(input.getItem(), 1, m);
                in.setTagCompound(input.getTagCompound());
                if (!k.contains("smeltingBlacklist", in) && !k.contains("smeltingList", in) && k.takes(in, output)) taken.add(in);
            }
            String file = "data/" + owner + "/recipe/" + k.folder() + "/" + (path.startsWith("smelting/") ? path.substring("smelting/".length()) : path);
            if (taken.size() == metas.size()) {
                put(out, file, json.deepCopy(), k);
            } else {
                for (ItemStack in : taken) put(out, file + "_" + in.getItemDamage(), writer.write(in, output, xp), k);
            }
        }
    }

    /** Whether every item named in {@code e} is the game's. */
    private static boolean names(com.google.gson.JsonElement e) {
        if (e == null) return true;
        if (e.isJsonArray()) {
            for (var x : e.getAsJsonArray()) if (!names(x)) return false;
            return true;
        }
        if (e.isJsonPrimitive()) return e.getAsString().startsWith("minecraft:");
        JsonObject o = e.getAsJsonObject();
        for (String key : new String[] {"item", "id", "items"}) if (o.has(key)) return names(o.get(key));
        return false;
    }

    /** The entries of the two lists themselves. */
    public void listed(Map<String, Supplier<byte[]>> out, Writer writer) {
        for (Kind k : kinds) {
            int n = 0;
            for (Map.Entry<?, ?> e : new ArrayList<>(k.listed().entrySet())) {
                if (!(e.getKey() instanceof ItemStack in) || !(e.getValue() instanceof ItemStack result) || k.contains("smeltingBlacklist", in)) continue;
                Object xp = BackportHosted.call(k.recipes().getClass(), k.recipes(), "getSmeltingExperience", new Class<?>[] {ItemStack.class}, result);
                put(out, "data/" + BackportHosted.MOD + "/recipe/" + k.folder() + "/listed_" + n++, writer.write(in, result, xp instanceof Float f ? f : 0F), k);
            }
        }
    }

    private static void put(Map<String, Supplier<byte[]>> out, String file, JsonObject json, Kind k) {
        if (json == null) return;
        json.addProperty("type", k.type());
        json.addProperty("category", k.folder().equals("smoking") ? "food" : "misc");
        json.addProperty("cookingtime", 100);
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        out.put(file + ".json", () -> bytes);
    }
}
