package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.HashMultiset;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multiset;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * 1.16-1.20.1's per-slot {@code ItemStack.getAttributeModifiers(slot)} on 1.21.1's per-stack attribute component. Forge's method answered the stack's
 * modifiers for the slot after its {@code ItemAttributeModifierEvent}, and a legacy mod's injection at its return added or removed modifiers there
 * (an infusion's bonus, a set bonus). The layer's mixin puts the method back ({@link LegacyAttributeSlots}); its body is {@link #base}: the modifiers
 * that apply in the slot as the stack has them, event included. Where the game takes the modifiers (NeoForge's {@code getAttributeModifiers()} posts
 * {@code ItemAttributeModifierEvent}), the layer's listener runs last (LOWEST, as the injection ran after Forge's event) and asks the method once per
 * slot 1.20.1 had: what the injections added comes into the event for that slot, what they removed goes, and every other listener's modifiers stay
 * as they are. A mod calling the method itself gets the event's answer and its injections' changes once, as on Forge.
 */
public final class AttributeSlots1201 {
    /** The slots 1.20.1 asked (1.21.1's BODY slot is new). */
    static final EquipmentSlot[] LEGACY_SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS,
            EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    /** The event the listener is folding the put-back's answers into: the base reads its current modifiers instead of posting it again. */
    private static final ThreadLocal<ItemAttributeModifierEvent> IN_EVENT = new ThreadLocal<>();
    /** Set while {@link #base} asks the stack outside the event: the listener stays out, so the injections' changes are not counted twice. */
    private static final ThreadLocal<Boolean> ASKING = new ThreadLocal<>();

    private AttributeSlots1201() {}

    public static void enable(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, ItemAttributeModifierEvent.class, AttributeSlots1201::onModifiers);
    }

    /** The put-back's body: the stack's modifiers that apply in {@code slot}, a fresh mutable map (the injections change it). */
    public static Multimap<Attribute, AttributeModifier> base(ItemStack stack, EquipmentSlot slot) {
        ItemAttributeModifierEvent event = IN_EVENT.get();
        List<ItemAttributeModifiers.Entry> entries;
        if (event != null) {
            entries = event.getModifiers();
        } else {
            ASKING.set(Boolean.TRUE);
            try {
                entries = stack.getAttributeModifiers().modifiers();
            } finally {
                ASKING.remove();
            }
        }
        return forSlot(entries, slot);
    }

    static Multimap<Attribute, AttributeModifier> forSlot(List<ItemAttributeModifiers.Entry> entries, EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> out = ArrayListMultimap.create();
        for (ItemAttributeModifiers.Entry e : entries) if (e.slot().test(slot)) out.put(e.attribute().value(), e.modifier());
        return out;
    }

    private static void onModifiers(ItemAttributeModifierEvent event) {
        if (ASKING.get() != null || IN_EVENT.get() != null) return;
        ItemStack stack = event.getItemStack();
        if (!hooked() || stack.isEmpty() || !((Object) stack instanceof LegacyAttributeSlots slots)) return;
        IN_EVENT.set(event);
        try {
            for (EquipmentSlot slot : LEGACY_SLOTS) {
                Multimap<Attribute, AttributeModifier> before = forSlot(event.getModifiers(), slot);
                Multimap<Attribute, AttributeModifier> after;
                try {
                    after = slots.getAttributeModifiers(slot);
                } catch (RuntimeException | LinkageError e) {
                    org.slf4j.LoggerFactory.getLogger("LegacyConnector/Attributes").debug("A legacy injection into getAttributeModifiers({}) failed", slot, e);
                    continue;
                }
                if (after == null) continue;
                apply(event, slot, before, after);
            }
        } finally {
            IN_EVENT.remove();
        }
    }

    private static volatile Boolean hooked;

    /**
     * Whether any mod merged a handler into {@code ItemStack} that takes the slot or the modifier map (an injection into the put-back): without one the
     * put-back answers what the event already holds, so the listener stays out of every stack's modifier lookup.
     */
    static boolean hooked() {
        Boolean h = hooked;
        if (h == null) hooked = h = scan(ItemStack.class);
        return h;
    }

    static boolean scan(Class<?> c) {
        for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
            boolean merged = LegacyEnchantmentViews.handlerName(m.getName());
            for (var a : m.getDeclaredAnnotations()) {
                if (!a.annotationType().getName().endsWith(".MixinMerged")) continue;
                merged = true;
                try {
                    Object mixin = a.annotationType().getMethod("mixin").invoke(a);
                    if (mixin instanceof String s && s.startsWith("org.kylepitcock.legacyconnector.")) merged = false;
                } catch (ReflectiveOperationException ignored) {
                    // keep it counted
                }
            }
            if (!merged) continue;
            for (Class<?> p : m.getParameterTypes()) if (p == EquipmentSlot.class || p == Multimap.class) return true;
        }
        return false;
    }

    /** Folds the difference between what the slot had and what the injections answered into the event, for that slot only. */
    static void apply(ItemAttributeModifierEvent event, EquipmentSlot slot, Multimap<Attribute, AttributeModifier> before,
                      Multimap<Attribute, AttributeModifier> after) {
        Multiset<Map.Entry<Attribute, AttributeModifier>> had = HashMultiset.create(before.entries());
        Multiset<Map.Entry<Attribute, AttributeModifier>> has = HashMultiset.create(after.entries());
        if (had.equals(has)) return;
        for (Map.Entry<Attribute, AttributeModifier> gone : Multisets(had, has)) {
            event.removeIf(e -> e.slot().test(slot) && e.attribute().value() == gone.getKey() && e.modifier().equals(gone.getValue()));
        }
        for (Map.Entry<Attribute, AttributeModifier> added : Multisets(has, had)) {
            event.addModifier(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(added.getKey()), added.getValue(), EquipmentSlotGroup.bySlot(slot));
        }
    }

    /** The entries of {@code a} beyond those of {@code b} (counted). */
    private static Multiset<Map.Entry<Attribute, AttributeModifier>> Multisets(Multiset<Map.Entry<Attribute, AttributeModifier>> a,
                                                                              Multiset<Map.Entry<Attribute, AttributeModifier>> b) {
        Multiset<Map.Entry<Attribute, AttributeModifier>> out = HashMultiset.create(a);
        com.google.common.collect.Multisets.removeOccurrences(out, b);
        return out;
    }
}
