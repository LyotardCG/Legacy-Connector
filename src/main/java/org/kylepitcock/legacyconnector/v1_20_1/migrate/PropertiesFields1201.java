package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/**
 * The fields of Forge 1.20.1's {@code Item.Properties} ({@code maxStackSize}, {@code maxDamage}, {@code rarity}, {@code foodProperties},
 * {@code isFireResistant}) read and written by a mod's own {@code Properties} subclass (a copy method that copies field by field: Draconic
 * Evolution's tech properties). 1.21.1 keeps these as data components in the properties' component builder: a read answers the component (or 1.20.1's
 * default), a write sets it as the matching builder method would.
 */
public final class PropertiesFields1201 {
    private static volatile Field components, map;

    private PropertiesFields1201() {}

    @SuppressWarnings("unchecked")
    private static <T> T component(Object properties, DataComponentType<T> type, T fallback) {
        try {
            if (components == null) components = field(Item.Properties.class, DataComponentMap.Builder.class);
            Object builder = components.get(properties);
            if (builder == null) return fallback;
            if (map == null) map = field(DataComponentMap.Builder.class, java.util.Map.class);
            Object value = ((java.util.Map<Object, Object>) map.get(builder)).get(type);
            return value == null ? fallback : (T) value;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return fallback;
        }
    }

    private static Field field(Class<?> owner, Class<?> type) throws NoSuchFieldException {
        for (Field f : owner.getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new NoSuchFieldException(owner.getName() + " " + type.getSimpleName());
    }

    public static int maxStackSize(Object properties) {
        return component(properties, DataComponents.MAX_STACK_SIZE, 64);
    }

    public static void setMaxStackSize(Object properties, int value) {
        ((Item.Properties) properties).component(DataComponents.MAX_STACK_SIZE, value);
    }

    public static int maxDamage(Object properties) {
        return component(properties, DataComponents.MAX_DAMAGE, 0);
    }

    /** 1.20.1's {@code durability(n)} set the field and a stack size of 1; a copied 0 is no durability. */
    public static void setMaxDamage(Object properties, int value) {
        if (value > 0) ((Item.Properties) properties).durability(value);
    }

    public static Rarity rarity(Object properties) {
        return component(properties, DataComponents.RARITY, Rarity.COMMON);
    }

    public static void setRarity(Object properties, Rarity value) {
        if (value != null) ((Item.Properties) properties).rarity(value);
    }

    public static FoodProperties food(Object properties) {
        return component(properties, DataComponents.FOOD, null);
    }

    public static void setFood(Object properties, FoodProperties value) {
        if (value != null) ((Item.Properties) properties).food(value);
    }

    public static boolean fireResistant(Object properties) {
        return component(properties, DataComponents.FIRE_RESISTANT, null) != null;
    }

    public static void setFireResistant(Object properties, boolean value) {
        if (value) ((Item.Properties) properties).component(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
    }

    /** {@code Item.rarity} (a field until 1.20.5): the item's rarity component. */
    public static Rarity itemRarity(Object item) {
        Rarity r = ((Item) item).components().get(DataComponents.RARITY);
        return r == null ? Rarity.COMMON : r;
    }
}
