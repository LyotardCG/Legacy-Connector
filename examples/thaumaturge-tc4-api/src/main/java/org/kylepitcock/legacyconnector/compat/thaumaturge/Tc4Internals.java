package org.kylepitcock.legacyconnector.compat.thaumaturge;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import thaumcraft.api.wands.WandCap;
import thaumcraft.api.wands.StaffRod;
import thaumcraft.api.wands.WandRod;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Library mode for the classes of Thaumcraft 4 that are not API: they come from the user's own Thaumcraft jar (see legacy-classes.txt) and load as
 * code only, because Thaumcraft's mod class never runs. What that leaves empty is filled here before the add-ons construct:
 * <ul>
 * <li>{@code Thaumcraft.proxy}: Thaumcraft's own common (or client) proxy object, whose methods are particle and effect calls;</li>
 * <li>the static item and block fields of {@code ConfigItems} / {@code ConfigBlocks}: an unregistered instance of the field's own class, so an
 * add-on's {@code new ItemStack(ConfigItems.itemResource, 1, 14)} and {@code instanceof} checks work. These objects are not in any registry: they
 * are inert stand-ins, never in the world, a tab or a recipe of Thaumaturge. Fields whose class cannot be built without Thaumcraft's own
 * initialisation stay null and are listed in the log.</li>
 * </ul>
 * Everything is reflective: this class names no Thaumcraft internals and holds none of its code.
 */
final class Tc4Internals {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Thaumcraft4");
    private static boolean done;

    private Tc4Internals() {}

    static synchronized void populate() {
        if (done) return;
        done = true;
        ClassLoader cl = Tc4Internals.class.getClassLoader();
        try {
            Class.forName("thaumcraft.common.Thaumcraft", true, cl);
        } catch (ClassNotFoundException | LinkageError e) {
            LOG.info("Thaumcraft 4 internals: not in your Thaumcraft jar or not loadable ({}); add-ons that use them will fail", e.toString());
            return;
        }
        proxy(cl);
        fill(cl, "thaumcraft.common.config.ConfigItems");
        fill(cl, "thaumcraft.common.config.ConfigBlocks");
        wands(cl);
        Tc4Roles.apply(cl);
        Tc4Research.apply();
        enchantments(cl);
    }

    /** The wand parts (API classes) the add-ons read from ConfigItems: built with approximate numbers, no wand item of Thaumcraft exists in the game. */
    private static void wands(ClassLoader cl) {
        try {
            Class<?> ci = Class.forName("thaumcraft.common.config.ConfigItems", true, cl);
            Item cap = (Item) ci.getField("itemWandCap").get(null);
            Item rod = (Item) ci.getField("itemWandRod").get(null);
            if (cap == null || rod == null) return;
            String[] caps = {"IRON", "COPPER", "GOLD", "SILVER", "THAUMIUM", "VOID"};
            float[] discount = {1.1f, 1.05f, 1.0f, 0.95f, 0.9f, 0.85f};
            for (int i = 0; i < caps.length; i++) {
                setIfNull(ci, "WAND_CAP_" + caps[i], new WandCap(caps[i].toLowerCase(java.util.Locale.ROOT), discount[i], new ItemStack(cap, 1, i), i < 2 ? 1 : 3));
            }
            String[] rods = {"WOOD", "GREATWOOD", "OBSIDIAN", "BLAZE", "ICE", "QUARTZ", "BONE", "REED", "SILVERWOOD"};
            int[] capacity = {25, 50, 75, 75, 75, 75, 75, 25, 100};
            for (int i = 0; i < rods.length; i++) {
                String tag = rods[i].toLowerCase(java.util.Locale.ROOT);
                setIfNull(ci, "WAND_ROD_" + rods[i], new WandRod(tag, capacity[i], new ItemStack(rod, 1, i), 1 + i / 3));
                if (i > 0) setIfNull(ci, "STAFF_ROD_" + rods[i], new StaffRod(tag, capacity[i] * 4, new ItemStack(rod, 1, i + 50), 1 + i / 3));
            }
            setIfNull(ci, "STAFF_ROD_PRIMAL", new StaffRod("primal", 500, new ItemStack(rod, 1, 100), 8));
            LOG.info("Thaumcraft 4 internals: wand caps and rods of ConfigItems built (approximate capacity and discount)");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("Thaumcraft 4 internals: wand caps and rods not built: {}", e.toString());
        }
    }

    /**
     * A field typed as the plain Block class: Thaumcraft's own block class of that name ({@code blockTaint} to {@code thaumcraft.common.blocks.BlockTaint})
     * when it builds without arguments, else a plain rock block. Never registered.
     */
    private static Block block(ClassLoader cl, String field) {
        if (field.startsWith("block") && field.length() > 5) {
            try {
                Class<?> k = Class.forName("thaumcraft.common.blocks.Block" + Character.toUpperCase(field.charAt(5)) + field.substring(6), true, cl);
                Constructor<?> c = k.getDeclaredConstructor();
                c.setAccessible(true);
                return (Block) c.newInstance();
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                // the plain stand-in below
            }
        }
        return new Block(Material.rock);
    }

    /** {@code Config.enchHaste} and {@code Config.enchRepair}: Thaumcraft's own enchantments, built on free ids (add-ons read their cost data). */
    private static void enchantments(ClassLoader cl) {
        try {
            Class<?> config = Class.forName("thaumcraft.common.config.Config", true, cl);
            for (Field f : config.getFields()) {
                if (!Modifier.isStatic(f.getModifiers()) || f.getType() != legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment.class
                        || !f.getName().startsWith("ench") || f.get(null) != null) continue;
                try {
                    Constructor<?> k = Class.forName("thaumcraft.common.lib.enchantment.Enchantment" + f.getName().substring(4), true, cl).getDeclaredConstructor(int.class, int.class);
                    int id = 70;
                    while (id < 255 && legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment.enchantmentsList[id] != null) id++;
                    f.set(null, k.newInstance(id, 2));
                    LOG.info("Thaumcraft 4 internals: Config.{} built (enchantment id {})", f.getName(), id);
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    LOG.info("Thaumcraft 4 internals: Config.{} left null: {}", f.getName(), e.toString());
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            LOG.warn("Thaumcraft 4 internals: Config enchantments not built: {}", e.toString());
        }
    }

    private static final String[] ITEM_PACKAGES = {"items.", "blocks.", "items.wands.", "items.armor.", "items.baubles.", "items.equipment.", "items.relics.", "items.golems.", "items.wands.foci."};

    /** A field typed as the plain Item class: Thaumcraft's own item class of that name ({@code itemWandCasting} is {@code ItemWandCasting}), when it builds without arguments. */
    private static Object itemOfOwnClass(ClassLoader cl, String field) {
        String simple = Character.toUpperCase(field.charAt(0)) + field.substring(1);
        for (String pkg : ITEM_PACKAGES) {
            try {
                Constructor<?> c = Class.forName("thaumcraft.common." + pkg + simple, true, cl).getDeclaredConstructor();
                c.setAccessible(true);
                return c.newInstance();
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                // the next package
            }
        }
        return null;
    }

    private static void setIfNull(Class<?> c, String field, Object value) throws ReflectiveOperationException {
        Field f = c.getField(field);
        if (f.get(null) == null) f.set(null, value);
    }

    private static void proxy(ClassLoader cl) {
        try {
            Class<?> tc = Class.forName("thaumcraft.common.Thaumcraft", true, cl);
            Field f = tc.getField("proxy");
            if (f.get(null) != null) return;
            Class<?> p = Class.forName("thaumcraft.common.CommonProxy", true, cl);
            f.set(null, p.getDeclaredConstructor().newInstance());
            LOG.info("Thaumcraft 4 internals: Thaumcraft.proxy set to its common proxy");
        } catch (ReflectiveOperationException | LinkageError e) {
            LOG.warn("Thaumcraft 4 internals: Thaumcraft.proxy stays null: {}", e.toString());
        }
    }

    private static void fill(ClassLoader cl, String className) {
        Class<?> c;
        try {
            c = Class.forName(className, true, cl);
        } catch (ClassNotFoundException | LinkageError e) {
            LOG.warn("Thaumcraft 4 internals: {} not loadable: {}", className, e.toString());
            return;
        }
        int filled = 0;
        List<String> left = new ArrayList<>();
        List<String> reasons = new ArrayList<>();
        for (Field f : c.getFields()) {
            int m = f.getModifiers();
            if (!Modifier.isStatic(m) || Modifier.isFinal(m) || f.getType().isPrimitive() || f.getType().isArray()) continue;
            try {
                if (f.get(null) != null) continue;
                Class<?> t = f.getType();
                if (t == Block.class) {
                    f.set(null, block(cl, f.getName()));
                    filled++;
                    continue;
                }
                if (t == legacyconnector.v1_7_10.net.minecraft.item.Item.class && f.getName().startsWith("item")) {
                    Object own = itemOfOwnClass(cl, f.getName());
                    if (own != null) {
                        f.set(null, own);
                        filled++;
                        continue;
                    }
                }
                if (Modifier.isAbstract(t.getModifiers()) || t.isInterface()) {
                    left.add(f.getName());
                    continue;
                }
                Constructor<?> k;
                try {
                    k = t.getDeclaredConstructor();
                } catch (NoSuchMethodException e) {
                    left.add(f.getName());
                    continue;
                }
                k.setAccessible(true);
                f.set(null, k.newInstance());
                filled++;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                Throwable root = e;
                while (root.getCause() != null && root.getCause() != root) root = root.getCause();
                left.add(f.getName());
                if (reasons.size() < 6) reasons.add(f.getName() + ": " + root);
            }
        }
        LOG.info("Thaumcraft 4 internals: {}: {} fields filled with unregistered stand-ins, {} left null{}", c.getSimpleName(), filled, left.size(),
                left.isEmpty() ? "" : " (" + String.join(", ", left.size() > 40 ? left.subList(0, 40) : left) + ")");
        for (String r : reasons) LOG.info("Thaumcraft 4 internals:   not built, {}", r);
    }
}
