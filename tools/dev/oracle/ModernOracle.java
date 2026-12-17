import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * The modern vanilla oracle: boots one Minecraft version's own server classes (1.16.5 to 1.21.1, remapped to Mojang names by
 * RemapMojang.java) headless and writes what its vanilla objects answer, as "kind TAB id TAB query TAB value" lines. Used to check the
 * layer's stand-ins of removed classes (enchantment classes, Material, damage sources, creative tabs) against the version they come from,
 * and to diff vanilla between versions (compare_modern.py). Reflection only, so one source serves every version: a query a version lacks
 * is simply absent from its file.
 *
 * <p>What is asked, generically: every public no-argument getter ({@code get/is/has/can/should/requires/use}...) returning a value
 * (primitive, String, enum, ResourceLocation, a registry object as its id); every getter whose only parameters are a block getter and a
 * position, with an empty level and the origin; the instance fields of the same value types, and one level into value objects (block
 * properties, Material, SoundType, food). Then per kind: block states (default state), items (default stack), enchantments per level and
 * their compatibility and item sets, mob effects, entity types, attributes, potions, and the static constants of the classes that held
 * vanilla's tables (Material, MaterialColor/MapColor, SoundType, DamageSource, Foods, Tiers, ArmorMaterials, CreativeModeTab).
 *
 * usage: java -cp server-mojang.jar;libraries/* ModernOracle.java <version> <out.tsv>
 */
public class ModernOracle {
    static PrintWriter out;
    static int lines;
    static ClassLoader cl = ModernOracle.class.getClassLoader();
    static Object registries;      // the class holding the built-in registries
    static Object emptyGetter, origin;
    static Class<?> blockGetter, blockPos, resourceLocation, registryClass;
    static final Map<Object, String> ids = new IdentityHashMap<>();   // registry objects -> "registry:id"
    static final Set<String> PREFIXES = Set.of("get", "is", "has", "can", "should", "requires", "use", "show", "ignit", "propagates",
            "dropsLoot", "allows", "blocks", "occlusion", "max", "min", "affects", "isRandomly", "hasDynamic");

    public static void main(String[] args) throws Exception {
        String version = args[0];
        out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(args[1]), StandardCharsets.UTF_8)));
        out.println("# modern vanilla oracle " + version + ": kind\tid\tquery\tvalue (Mojang's game, generated; never committed)");
        Class<?> sc = Class.forName("net.minecraft.SharedConstants");
        try { sc.getMethod("tryDetectVersion").invoke(null); } catch (NoSuchMethodException ignored) {}
        Class<?> boot = Class.forName("net.minecraft.server.Bootstrap");
        boot.getMethod("bootStrap").invoke(null);
        resourceLocation = Class.forName("net.minecraft.resources.ResourceLocation");
        blockGetter = Class.forName("net.minecraft.world.level.BlockGetter");
        blockPos = Class.forName("net.minecraft.core.BlockPos");
        origin = blockPos.getField("ZERO").get(null);
        emptyGetter = Class.forName("net.minecraft.world.level.EmptyBlockGetter").getField("INSTANCE").get(null);
        Class<?> holder;
        try { holder = Class.forName("net.minecraft.core.registries.BuiltInRegistries"); }
        catch (ClassNotFoundException e) { holder = Class.forName("net.minecraft.core.Registry"); }
        registryClass = Class.forName("net.minecraft.core.Registry");
        // ids of every registry object first, so references print as ids
        Map<String, Object> regs = new TreeMap<>();
        for (Field f : holder.getFields()) {
            if (!Modifier.isStatic(f.getModifiers()) || !registryClass.isAssignableFrom(f.getType())) continue;
            Object r = f.get(null);
            if (r == null) continue;
            regs.put(f.getName(), r);
            for (Object o : (Iterable<?>) r) {
                Object key = call(r, "getKey", o);
                if (key != null) ids.putIfAbsent(o, f.getName().toLowerCase(Locale.ROOT) + ":" + key);
            }
        }
        for (var e : regs.entrySet()) row("registry", e.getKey(), "size", String.valueOf(count((Iterable<?>) e.getValue())));
        for (String[] s : STATIC_CLASSES) nameConstants(s[0], s[1]);
        dumpRegistry(regs, "BLOCK", "block", o -> {
            Object state = call(o, "defaultBlockState");
            if (state != null) generic("block_state", id(o), state, 0);
        });
        Class<?> itemStack = Class.forName("net.minecraft.world.item.ItemStack");
        Class<?> itemLike = Class.forName("net.minecraft.world.level.ItemLike");
        dumpRegistry(regs, "ITEM", "item", o -> {
            try {
                Object stack = itemStack.getConstructor(itemLike).newInstance(o);
                generic("item_stack", id(o), stack, 0);
            } catch (Throwable t) { row("item_stack", id(o), "error", t.toString()); }
        });
        dumpRegistry(regs, "ENCHANTMENT", "enchantment", o -> enchantment(o, regs));
        for (String r : List.of("MOB_EFFECT", "ENTITY_TYPE", "ATTRIBUTE", "POTION", "BLOCK_ENTITY_TYPE", "FLUID", "VILLAGER_PROFESSION",
                "PAINTING_VARIANT", "MOTIVE", "SOUND_EVENT", "PARTICLE_TYPE", "MENU", "RECIPE_SERIALIZER", "CREATIVE_MODE_TAB", "STAT_TYPE",
                "GAME_EVENT", "POINT_OF_INTEREST_TYPE", "VILLAGER_TYPE", "CAT_VARIANT", "FROG_VARIANT", "INSTRUMENT", "DECORATED_POT_PATTERNS")) {
            dumpRegistry(regs, r, r.toLowerCase(Locale.ROOT), o -> {});
        }
        for (String[] s : STATIC_CLASSES) statics(s[0], s[1]);
        dataIndex();
        out.close();
        System.out.println("oracle " + version + ": " + lines + " answers -> " + args[1]);
    }

    static final String[][] STATIC_CLASSES = new String[][] {
                {"net.minecraft.world.level.material.Material", null}, {"net.minecraft.world.level.material.MaterialColor", null},
                {"net.minecraft.world.level.material.MapColor", null}, {"net.minecraft.world.level.block.SoundType", null},
                {"net.minecraft.world.damagesource.DamageSource", null}, {"net.minecraft.world.food.Foods", "net.minecraft.world.food.FoodProperties"},
                {"net.minecraft.world.item.Tiers", null}, {"net.minecraft.world.item.ArmorMaterials", null}, {"net.minecraft.world.item.Rarity", null},
                {"net.minecraft.world.item.CreativeModeTab", null}, {"net.minecraft.world.item.enchantment.EnchantmentCategory", null},
                {"net.minecraft.world.entity.MobType", null}, {"net.minecraft.world.level.material.PushReaction", null},
                {"net.minecraft.world.item.CreativeModeTabs", "net.minecraft.resources.ResourceKey"}};

    /** Vanilla's named constants (Material.STONE, SoundType.WOOD, a creative tab) print by name wherever an object holds one. */
    static void nameConstants(String cls, String type) {
        try {
            Class<?> c = Class.forName(cls);
            Class<?> t = type == null ? c : Class.forName(type);
            for (Field f : c.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) || !t.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                Object v = f.get(null);
                if (v != null && !(v instanceof Enum<?>)) ids.putIfAbsent(v, c.getSimpleName() + ":" + f.getName());
            }
            if (c.getSimpleName().equals("CreativeModeTab")) {
                Object[] a = (Object[]) c.getField("TABS").get(null);
                for (Object tab : a) if (tab != null) ids.putIfAbsent(tab, "CreativeModeTab:" + call(tab, "getRecipeFolderName"));
            }
        } catch (Throwable ignored) {
            // the class does not exist in this version
        }
    }

    interface Each { void run(Object o) throws Exception; }

    static void dumpRegistry(Map<String, Object> regs, String name, String kind, Each extra) {
        Object r = regs.get(name);
        if (r == null) return;
        for (Object o : (Iterable<?>) r) {
            generic(kind, id(o), o, 0);
            try { extra.run(o); } catch (Throwable t) { row(kind, id(o), "error", t.toString()); }
        }
    }

    // ------------------------------------------------------------------ enchantments (registry objects until 1.20.1)

    static void enchantment(Object e, Map<String, Object> regs) throws Exception {
        int max = (int) call(e, "getMaxLevel"), min = (int) call(e, "getMinLevel");
        for (int l = min; l <= max + 1; l++) {
            row("enchantment", id(e), "getMinCost(" + l + ")", str(call(e, "getMinCost", l)));
            row("enchantment", id(e), "getMaxCost(" + l + ")", str(call(e, "getMaxCost", l)));
        }
        List<String> incompatible = new ArrayList<>();
        for (Object o : (Iterable<?>) regs.get("ENCHANTMENT")) {
            Object ok = call(e, "isCompatibleWith", o);
            if (Boolean.FALSE.equals(ok) && o != e) incompatible.add(id(o));
        }
        row("enchantment", id(e), "incompatibleWith", String.join(",", incompatible));
        Class<?> itemStack = Class.forName("net.minecraft.world.item.ItemStack");
        Class<?> itemLike = Class.forName("net.minecraft.world.level.ItemLike");
        List<String> canEnchant = new ArrayList<>();
        for (Object item : (Iterable<?>) regs.get("ITEM")) {
            Object stack = itemStack.getConstructor(itemLike).newInstance(item);
            if (Boolean.TRUE.equals(call(e, "canEnchant", stack))) canEnchant.add(id(item));
        }
        row("enchantment", id(e), "canEnchant", canEnchant.size() + ":" + String.join(",", canEnchant));
        Object mobTypeUndead = staticField("net.minecraft.world.entity.MobType", "UNDEAD");
        if (mobTypeUndead != null) {
            for (String t : List.of("UNDEFINED", "UNDEAD", "ARTHROPOD", "ILLAGER", "WATER"))
                for (int l = min; l <= max; l++)
                    row("enchantment", id(e), "getDamageBonus(" + l + "," + t + ")", str(call(e, "getDamageBonus", l, staticField("net.minecraft.world.entity.MobType", t))));
        }
    }

    // ------------------------------------------------------------------ generic

    static void generic(String kind, String id, Object o, int depth) {
        Set<String> done = new HashSet<>();
        for (Method m : o.getClass().getMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getDeclaringClass() == Object.class) continue;
            String n = m.getName();
            if (!prefixed(n) || !done.add(n + Arrays.toString(m.getParameterTypes()))) continue;
            Object[] a;
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 0) a = new Object[0];
            else if (p.length == 2 && p[0] == blockGetter && p[1] == blockPos) a = new Object[] {emptyGetter, origin};
            else if (p.length == 1 && p[0] == blockGetter) a = new Object[] {emptyGetter};
            else continue;
            if (!valueType(m.getReturnType())) continue;
            try {
                m.setAccessible(true);
                Object v = m.invoke(o, a);
                row(kind, id, n + (p.length == 0 ? "" : "(level,pos)"), str(v));
            } catch (Throwable t) {
                // a getter that needs a world or a registry access the bare bootstrap lacks
            }
        }
        fields(kind, id, o, "", depth);
    }

    static void fields(String kind, String id, Object o, String prefix, int depth) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(o);
                    String n = prefix + f.getName();
                    if (valueType(f.getType()) || (v != null && ids.containsKey(v))) row(kind, id, "." + n, str(v));
                    else if (v != null && depth < 1 && valueObject(v.getClass())) fields(kind, id, v, n + ".", depth + 1);
                } catch (Throwable ignored) {
                    // module or record access
                }
            }
        }
    }

    static boolean valueObject(Class<?> c) {
        String n = c.getName();
        return n.endsWith("Material") || n.endsWith("MaterialColor") || n.endsWith("MapColor") || n.endsWith("SoundType") || n.endsWith("FoodProperties")
                || n.endsWith("$Properties") || n.endsWith("EntityDimensions") || n.endsWith("Rarity") || n.contains("Tier") || n.endsWith("ArmorMaterial");
    }

    static void statics(String cls, String type) {
        Class<?> c;
        try { c = Class.forName(cls); } catch (Throwable e) { return; }
        Class<?> t;
        try { t = type == null ? c : Class.forName(type); } catch (Throwable e) { return; }
        for (Field f : c.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) || !t.isAssignableFrom(f.getType())) continue;
            try {
                f.setAccessible(true);
                Object v = f.get(null);
                if (v == null) continue;
                String kind = "static:" + c.getSimpleName();
                row(kind, f.getName(), "value", v instanceof Enum<?> en ? en.name() : valueType(v.getClass()) ? str(v) : "present");
                generic(kind, f.getName(), v, 0);
            } catch (Throwable ignored) {
            }
        }
        if (c.getSimpleName().equals("CreativeModeTab")) { // before 1.19.3: the TABS array holds the order
            try {
                Field tabs = c.getField("TABS");
                Object[] a = (Object[]) tabs.get(null);
                for (int i = 0; i < a.length; i++) if (a[i] != null) generic("creative_tab", String.valueOf(i), a[i], 0);
            } catch (Throwable ignored) {}
        }
    }

    /** Names of the data files of the jar (damage types, enchantments, recipes...): what moved to data between the versions. */
    static void dataIndex() {
        try (var fs = FileSystems.newFileSystem(Path.of(Class.forName("net.minecraft.server.Bootstrap").getProtectionDomain().getCodeSource().getLocation().toURI()))) {
            Path data = fs.getPath("data", "minecraft");
            if (!Files.exists(data)) return;
            Map<String, Integer> counts = new TreeMap<>();
            try (var s = Files.walk(data)) {
                s.filter(Files::isRegularFile).forEach(p -> {
                    String rel = data.relativize(p).toString().replace('\\', '/');
                    int slash = rel.lastIndexOf('/');
                    String dir = slash < 0 ? "" : rel.substring(0, slash);
                    counts.merge(dir, 1, Integer::sum);
                    if (dir.equals("damage_type") || dir.equals("enchantment") || dir.equals("trim_material") || dir.equals("trim_pattern")
                            || dir.equals("chat_type") || dir.equals("banner_pattern") || dir.equals("jukebox_song") || dir.equals("painting_variant")) {
                        try { row("data:" + dir, rel.substring(slash + 1), "json", Files.readString(p).replaceAll("\\s+", "")); } catch (IOException ignored) {}
                    }
                });
            }
            counts.forEach((d, n) -> row("data_dir", d, "files", String.valueOf(n)));
        } catch (Throwable t) {
            row("data_dir", "-", "error", t.toString());
        }
    }

    // ------------------------------------------------------------------ helpers

    static boolean prefixed(String n) {
        for (String p : PREFIXES) if (n.startsWith(p) && (n.length() == p.length() || Character.isUpperCase(n.charAt(p.length())) || p.length() > 4)) return true;
        return false;
    }

    static boolean valueType(Class<?> t) {
        return t.isPrimitive() && t != void.class || t == String.class || Number.class.isAssignableFrom(t) || t == Boolean.class || t.isEnum()
                || t == resourceLocation || (t.isArray() && valueType(t.getComponentType()));
    }

    static String id(Object o) {
        String s = ids.get(o);
        return s != null ? s.substring(s.indexOf(':') + 1) : String.valueOf(o);
    }

    static String str(Object v) {
        if (v == null) return "null";
        String reg = ids.get(v);
        if (reg != null) return reg;
        if (v instanceof Enum<?> e) return e.name();
        if (v instanceof Float f) return f.toString();
        if (v.getClass().isArray()) {
            StringBuilder b = new StringBuilder("[");
            for (int i = 0; i < Array.getLength(v); i++) b.append(i == 0 ? "" : ",").append(str(Array.get(v, i)));
            return b.append(']').toString();
        }
        return String.valueOf(v).replace('\t', ' ').replace('\n', ' ');
    }

    static void row(String kind, String id, String query, String value) {
        out.print(kind); out.print('\t'); out.print(id); out.print('\t'); out.print(query); out.print('\t'); out.println(value);
        lines++;
    }

    static int count(Iterable<?> it) {
        int n = 0;
        for (Object ignored : it) n++;
        return n;
    }

    static Object staticField(String cls, String name) {
        try { return Class.forName(cls).getField(name).get(null); } catch (Throwable t) { return null; }
    }

    /** Calls the public method of that name whose parameters accept the arguments; null when there is none or it throws. */
    static Object call(Object o, String name, Object... args) {
        outer:
        for (Method m : o.getClass().getMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
            Class<?>[] p = m.getParameterTypes();
            for (int i = 0; i < p.length; i++) {
                Class<?> want = p[i].isPrimitive() ? box(p[i]) : p[i];
                if (args[i] != null && !want.isInstance(args[i])) continue outer;
            }
            try { m.setAccessible(true); return m.invoke(o, args); } catch (Throwable t) { return null; }
        }
        return null;
    }

    static Class<?> box(Class<?> p) {
        return p == int.class ? Integer.class : p == boolean.class ? Boolean.class : p == float.class ? Float.class : p == double.class ? Double.class
                : p == long.class ? Long.class : p == short.class ? Short.class : p == byte.class ? Byte.class : Character.class;
    }
}
