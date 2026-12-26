package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_20_1.ComponentFields1201;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.ModifyDefaultComponentsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reflective reads and writes of the item fields that became default data components ({@link ComponentFields1201}: {@code Item.maxDamage},
 * {@code Item.maxStackSize}). A write made while mods load (a mod that scales every tool's durability in its common setup) is kept and becomes the
 * item's default component in {@link ModifyDefaultComponentsEvent}, which NeoForge posts after common setup, the way a native mod changes an item's
 * defaults; a write during that event is applied at once. A read answers the value written last, else the item's component. A write after the default
 * components were built replaces the item's default component map: stacks made from then on carry it, existing stacks keep theirs.
 * Mods' accessor setters of those fields and of {@code isFireResistant}, {@code rarity} and {@code foodProperties} (their components) go the same way.
 */
public final class ItemComponentFields1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ItemComponentFields1201");
    /** The values legacy code wrote, by item and stand-in field name, until the default components are built. */
    private static final Map<Item, Map<String, Integer>> PENDING = new ConcurrentHashMap<>();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();
    private static volatile boolean applied;

    private ItemComponentFields1201() {}

    /** {@code Field.get(target)} / {@code getInt} of a stand-in: the item's value of that field, boxed as an int field's value is. */
    public static Object get(Field field, Object target) {
        return getInt(field, target);
    }

    public static int getInt(Field field, Object target) {
        Item item = item(field, target);
        Map<String, Integer> pending = PENDING.get(item);
        Integer written = pending == null ? null : pending.get(field.getName());
        if (written != null) return written;
        DataComponentMap components = item.components();
        return switch (field.getName()) {
            case ComponentFields1201.MAX_DAMAGE -> components.getOrDefault(DataComponents.MAX_DAMAGE, 0);
            case ComponentFields1201.MAX_STACK_SIZE -> components.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
            default -> throw new IllegalStateException("no component field " + field.getName());
        };
    }

    /** {@code Field.set(target, value)} of a stand-in: as on an int field, a boxed int, short, byte or char is taken, anything else fails. */
    public static void set(Field field, Object target, Object value) {
        int v;
        if (value instanceof Integer || value instanceof Short || value instanceof Byte) v = ((Number) value).intValue();
        else if (value instanceof Character c) v = c;
        else throw new IllegalArgumentException("Can not set int field " + field.getName() + " of " + Item.class.getName() + " to "
                + (value == null ? "null value" : value.getClass().getName()));
        setInt(field, target, v);
    }

    public static void setInt(Field field, Object target, int value) {
        writeInt(item(field, target), field.getName(), value);
    }

    /** A mod's accessor setter of 1.20.1 {@code Item.maxStackSize}: as a reflective write (kept until the default components are built). */
    public static void setMaxStackSize(Item item, int value) {
        writeInt(item, ComponentFields1201.MAX_STACK_SIZE, value);
    }

    /** A mod's accessor setter of 1.20.1 {@code Item.maxDamage}. */
    public static void setMaxDamage(Item item, int value) {
        writeInt(item, ComponentFields1201.MAX_DAMAGE, value);
    }

    /** A mod's accessor setter of 1.20.1 {@code Item.isFireResistant}: the fire resistant component, set or removed. */
    public static void setFireResistant(Item item, boolean value) {
        writeComponent(item, DataComponents.FIRE_RESISTANT, value ? net.minecraft.util.Unit.INSTANCE : null);
    }

    /** A mod's accessor setter of 1.20.1 {@code Item.rarity}: the rarity component. */
    public static void setRarity(Item item, net.minecraft.world.item.Rarity value) {
        writeComponent(item, DataComponents.RARITY, value);
    }

    /** A mod's accessor setter of 1.20.1 {@code Item.foodProperties}: the food component, set or removed. */
    public static void setFoodProperties(Item item, net.minecraft.world.food.FoodProperties value) {
        writeComponent(item, DataComponents.FOOD, value);
    }

    /** The values of other default components legacy code wrote (an absent value: removed), by item, until the default components are built. */
    private static final Map<Item, Map<DataComponentType<?>, java.util.Optional<?>>> PENDING_COMPONENTS = new ConcurrentHashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> void writeComponent(Item item, DataComponentType<T> type, T value) {
        if (!applied) {
            PENDING_COMPONENTS.computeIfAbsent(item, k -> new ConcurrentHashMap<>()).put(type, java.util.Optional.ofNullable(value));
            return;
        }
        if (net.neoforged.neoforge.internal.RegistrationEvents.canModifyComponents()) {
            DataComponentPatch.Builder b = DataComponentPatch.builder();
            if (value == null) b.remove(type);
            else b.set(type, value);
            item.modifyDefaultComponentsFrom(b.build());
            return;
        }
        DataComponentPatch.Builder b = DataComponentPatch.builder();
        if (value == null) b.remove(type);
        else b.set(type, value);
        applyLate(item, b.build(), String.valueOf(type));
    }

    private static void writeInt(Item item, String name, int value) {
        if (!applied) {
            PENDING.computeIfAbsent(item, k -> new ConcurrentHashMap<>()).put(name, value);
            return;
        }
        if (net.minecraftforge.internal.RegistrationEvents.canModifyComponents()) {
            item.modifyDefaultComponentsFrom(patch(item, name.equals(ComponentFields1201.MAX_DAMAGE) ? value : null,
                    name.equals(ComponentFields1201.MAX_STACK_SIZE) ? value : null));
            return;
        }
        applyLate(item, patch(item, name.equals(ComponentFields1201.MAX_DAMAGE) ? value : null,
                name.equals(ComponentFields1201.MAX_STACK_SIZE) ? value : null), name);
    }

    /**
     * A write after the default components were built (a script mod's item modification runs after common setup): 1.20.1 kept these as plain fields that
     * every stack read, so a late write still counted. The item's default component map is replaced as NeoForge's own modification builds it; stacks
     * made from then on carry the change, stacks that exist already keep the defaults they were made with (logged once per item and field).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void applyLate(Item item, DataComponentPatch patch, String what) {
        if (patch.isEmpty()) return;
        DataComponentMap.Builder b = DataComponentMap.builder().addAll(item.components());
        for (Map.Entry<DataComponentType<?>, java.util.Optional<?>> e : patch.entrySet()) b.set((DataComponentType) e.getKey(), e.getValue().orElse(null));
        item.components = b.build();
        if (WARNED.add(item + "." + what)) {
            LOG.info("legacy code set {} of {} after the default components were built; applied to stacks made from now on", what, item);
        }
    }

    /**
     * An item class that overrides {@code Item.isFireResistant()} (1.16 to 1.20.1; marked by forward/1.20.1/mc-bridges.tsv). 1.21.1 reads a component, so
     * such an item burned in lava; its own answer becomes the component.
     */
    public interface FireResistance {
        boolean isFireResistant();
    }

    static void askFireResistance(Iterable<Item> items) {
        for (Item item : items) {
            if (!(item instanceof FireResistance own)) continue;
            try {
                PENDING_COMPONENTS.computeIfAbsent(item, k -> new ConcurrentHashMap<>()).put(DataComponents.FIRE_RESISTANT,
                        own.isFireResistant() ? java.util.Optional.of(net.minecraft.util.Unit.INSTANCE) : java.util.Optional.empty());
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Fire resistance of {} could not be read: {}", item, e.toString());
            }
        }
    }

    /** Mod bus listener of the runtime: every recorded write becomes the item's default components. */
    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        askFireResistance(net.minecraft.core.registries.BuiltInRegistries.ITEM);
        applied = true;
        int n = 0;
        for (Map.Entry<Item, Map<String, Integer>> e : PENDING.entrySet()) {
            Item item = e.getKey();
            Map<String, Integer> written = e.getValue();
            DataComponentPatch patch = patch(item, written.get(ComponentFields1201.MAX_DAMAGE), written.get(ComponentFields1201.MAX_STACK_SIZE));
            if (patch.isEmpty()) continue;
            event.modify(item, builder -> copy(patch, builder));
            n++;
        }
        PENDING.clear();
        if (n > 0) LOG.info("{} item(s) took max damage or stack size written by legacy code through reflection", n);
        int m = 0;
        for (Map.Entry<Item, Map<DataComponentType<?>, java.util.Optional<?>>> e : PENDING_COMPONENTS.entrySet()) {
            DataComponentPatch.Builder b = DataComponentPatch.builder();
            for (Map.Entry<DataComponentType<?>, java.util.Optional<?>> c : e.getValue().entrySet()) put(b, c.getKey(), c.getValue());
            DataComponentPatch patch = b.build();
            event.modify(e.getKey(), builder -> copy(patch, builder));
            m++;
        }
        PENDING_COMPONENTS.clear();
        if (m > 0) LOG.info("{} item(s) took fire resistance, rarity or food from legacy code", m);
    }

    private static DataComponentPatch patch(Item item, Integer newDamage, Integer newStack) {
        DataComponentMap c = item.components();
        Map<String, Integer> changes = ComponentFields1201.resolve(c.get(DataComponents.MAX_DAMAGE), c.getOrDefault(DataComponents.MAX_STACK_SIZE, 1),
                c.has(DataComponents.DAMAGE), newDamage, newStack);
        DataComponentPatch.Builder b = DataComponentPatch.builder();
        for (Map.Entry<String, Integer> e : changes.entrySet()) {
            DataComponentType<Integer> type = switch (e.getKey()) {
                case ComponentFields1201.MAX_DAMAGE -> DataComponents.MAX_DAMAGE;
                case ComponentFields1201.MAX_STACK_SIZE -> DataComponents.MAX_STACK_SIZE;
                default -> DataComponents.DAMAGE;
            };
            if (e.getValue() == null) b.remove(type);
            else b.set(type, e.getValue());
        }
        return b.build();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void put(DataComponentPatch.Builder b, DataComponentType type, java.util.Optional<?> value) {
        if (value.isPresent()) b.set(type, value.get());
        else b.remove(type);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void copy(DataComponentPatch patch, DataComponentPatch.Builder builder) {
        for (Map.Entry<DataComponentType<?>, java.util.Optional<?>> e : patch.entrySet()) {
            if (e.getValue().isPresent()) builder.set((DataComponentType) e.getKey(), e.getValue().get());
            else builder.remove(e.getKey());
        }
    }

    /** The receiver as {@code Field.get/set} checks it on an instance field of {@code Item}. */
    private static Item item(Field field, Object target) {
        if (target == null) throw new NullPointerException("Cannot get field " + field.getName() + " of a null Item");
        if (!(target instanceof Item item)) {
            throw new IllegalArgumentException("Can not set int field " + Item.class.getName() + "." + field.getName() + " to " + target.getClass().getName());
        }
        return item;
    }
}
