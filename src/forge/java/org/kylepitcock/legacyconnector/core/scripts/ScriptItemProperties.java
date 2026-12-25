package org.kylepitcock.legacyconnector.core.scripts;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Item properties legacy scripts set ({@code <item>.maxStackSize = 16}, {@code .maxDamage}, {@code .displayName}): CraftTweaker changed the
 * item itself at startup; in 1.20.1 those are still the item's own fields, set once when loading is complete. A script runtime registers a {@link #source} that runs its scripts' startup pass and returns the
 * properties with modern item ids; {@link #apply()} sets them and sets the legacy item's own field too, since legacy code reads it.
 */
public final class ScriptItemProperties {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Scripts");

    /** One property: the modern item, the legacy name and version (for the legacy field), the property and its value. */
    public record Property(String item, String version, String legacyName, String property, Object value) {}

    private static volatile Supplier<List<Property>> source;
    private static volatile List<Property> applied = List.of();

    private ScriptItemProperties() {}

    /** The startup pass of a script runtime; asked once, when loading is complete. */
    public static void source(Supplier<List<Property>> s) {
        source = s;
    }

    /** What the last startup pass applied (for reports). */
    public static List<Property> applied() {
        return applied;
    }

    public static void apply() {
        Supplier<List<Property>> s = source;
        if (s == null) return;
        List<Property> props;
        try {
            props = s.get();
        } catch (RuntimeException | LinkageError e) {
            LOG.error("Legacy script item properties could not be read", e);
            return;
        }
        if (props == null || props.isEmpty()) return;
        List<Property> done = new java.util.ArrayList<>();
        for (Property p : props) {
            ResourceLocation id = p.item() == null ? null : ResourceLocation.tryParse(p.item());
            Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
            if (item == Items.AIR) continue;
            if (apply(item, p)) {
                legacyField(p);
                done.add(p);
            }
        }
        applied = List.copyOf(done);
        LOG.info("Legacy script item properties: {} of {} applied", done.size(), props.size());
    }

    /** Names scripts gave items ({@code displayName}), answered by {@code mixin.ScriptItemNameMixin}. */
    public static final java.util.Map<Item, Component> NAMES = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean apply(Item item, Property p) {
        Object v = p.value();
        switch (p.property()) {
            case "maxStackSize" -> {
                int size = Math.max(1, Math.min(64, toInt(v)));
                if (item.maxDamage > 0 && size > 1) {
                    LOG.warn("Legacy script: {} has durability, so it keeps a stack size of 1 (maxStackSize {} not applied)", p.item(), size);
                    return false;
                }
                item.maxStackSize = size;
                return true;
            }
            case "maxDamage" -> {
                item.maxDamage = Math.max(0, toInt(v));
                if (item.maxDamage > 0) item.maxStackSize = 1;
                return true;
            }
            case "displayName" -> {
                if (v == null) return false;
                // legacy names carry section-sign formatting codes; a literal component keeps them
                NAMES.put(item, Component.literal(String.valueOf(v)));
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void legacyField(Property p) {
        if (p.legacyName() == null || p.version() == null) return;
        String full = p.legacyName().indexOf(':') < 0 ? "minecraft:" + p.legacyName() : p.legacyName();
        String prop = p.property();
        if (!prop.equals("maxStackSize") && !prop.equals("maxDamage")) return;
        int value = toInt(p.value());
        try {
            if (p.version().startsWith("1.7")) {
                var item = org.kylepitcock.legacyconnector.v1_7_10.bridge.ItemBridge.byName(full);
                if (item == null) return;
                if (prop.equals("maxStackSize")) item.setMaxStackSize(value);
                else item.setMaxDamage(value);
            } else if (p.version().startsWith("1.12")) {
                var item = legacyconnector.v1_12_2.net.minecraft.item.Item.getByNameOrId(full);
                if (item == null) return;
                if (prop.equals("maxStackSize")) item.setMaxStackSize(value);
                else item.setMaxDamage(value);
            }
        } catch (RuntimeException | LinkageError e) {
            // not a legacy item: its components are all there is
        }
    }

    private static int toInt(Object v) {
        if (v instanceof Number n) return (int) Math.round(n.doubleValue());
        try {
            return v == null ? 0 : (int) Math.round(Double.parseDouble(String.valueOf(v)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
