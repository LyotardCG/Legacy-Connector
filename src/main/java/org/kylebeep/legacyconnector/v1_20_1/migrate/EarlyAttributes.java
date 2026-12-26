package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.LoggerFactory;

/**
 * Forge's own attributes as 1.13.2 to 1.15.2 had them: plain constants of {@code LivingEntity}, there before anything is registered, so mods read them while
 * they are built (an effect's modifiers in a static initializer). NeoForge makes the object when attributes are registered. An object asked for earlier is
 * made here by NeoForge's own supplier, and its register is handed that same object: the one a mod keeps is the registered one.
 */
public final class EarlyAttributes {
    private static final Map<Attribute, Holder<Attribute>> EARLY = Collections.synchronizedMap(new IdentityHashMap<>());

    private EarlyAttributes() {}

    public static Attribute swimSpeed() {
        return value(NeoForgeMod.SWIM_SPEED);
    }

    public static Attribute nametagDistance() {
        return value(NeoForgeMod.NAMETAG_DISTANCE);
    }

    private static synchronized Attribute value(Holder<Attribute> holder) {
        if (holder.isBound()) return holder.value();
        synchronized (EARLY) {
            for (Map.Entry<Attribute, Holder<Attribute>> e : EARLY.entrySet()) if (e.getValue() == holder) return e.getKey();
        }
        Attribute made = make(holder);
        return made == null ? holder.value() : made;
    }

    @SuppressWarnings("unchecked")
    private static Attribute make(Holder<Attribute> holder) {
        try {
            Field register = NeoForgeMod.class.getDeclaredField("ATTRIBUTES"), entries = DeferredRegister.class.getDeclaredField("entries");
            register.setAccessible(true);
            entries.setAccessible(true);
            for (var e : ((Map<DeferredHolder<Attribute, ?>, Supplier<? extends Attribute>>) entries.get(register.get(null))).entrySet()) {
                if (e.getKey() != holder) continue;
                Attribute made = e.getValue().get();
                e.setValue(() -> made);
                EARLY.put(made, holder);
                return made;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector").warn("Cannot make {} before attributes are registered", holder, e);
        }
        return null;
    }

    /** An attribute made before attributes are registered, and the holder of the entry it will get. */
    public static void put(Attribute attribute, Holder<Attribute> holder) {
        EARLY.put(attribute, holder);
    }

    /** The entry went to another attribute: this one has none. */
    public static void remove(Attribute attribute) {
        EARLY.remove(attribute);
    }

    /** The holder an object noted here will be registered under, null for any other attribute. An entity's attribute map finds it by its name. */
    static Holder<Attribute> holder(Attribute attribute) {
        return EARLY.get(attribute);
    }
}
