package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraftforge.event.ModifyDefaultComponentsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@code defaultModifiers} multimap of 1.20.1's {@code SwordItem}, {@code DiggerItem} and {@code TridentItem}: the weapon's or tool's main-hand modifiers, which mods widen
 * and extend in their item's constructor (an extra attribute next to the attack damage and speed). 1.21.1 keeps them in the item's default
 * {@code attribute_modifiers} component. A write is kept here and becomes that component in {@link ModifyDefaultComponentsEvent}, the way a native mod
 * changes an item's default components; the attributes are looked up there, when every mod's attributes are registered. A read answers the map written
 * last, or the item's component. A write after the components were built replaces the item's default components (stacks made from then on).
 */
public final class LegacyItemModifiers {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ItemModifiers1201");
    private static final Map<Item, List<Map.Entry<Attribute, AttributeModifier>>> PENDING = new ConcurrentHashMap<>();
    private static volatile boolean applied;

    private LegacyItemModifiers() {}

    /** A read of {@code defaultModifiers}: the main-hand modifiers of the item. */
    public static Multimap<Attribute, AttributeModifier> get(Object item) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> out = ImmutableMultimap.builder();
        List<Map.Entry<Attribute, AttributeModifier>> pending = PENDING.get((Item) item);
        if (pending != null) {
            for (Map.Entry<Attribute, AttributeModifier> e : pending) out.put(e.getKey(), e.getValue());
            return out.build();
        }
        for (ItemAttributeModifiers.Entry e : ((Item) item).components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            out.put(e.attribute().value(), e.modifier());
        }
        return out.build();
    }

    /** A write of {@code defaultModifiers}: the item's main-hand modifiers become the map's. */
    public static void set(Object item, Multimap<Attribute, AttributeModifier> map) {
        if (applied) {
            // 1.20.1 read the field live: a late write (a script mod's item modification runs after common setup) still counts, for stacks made from now on
            net.minecraft.core.component.DataComponentPatch patch = net.minecraft.core.component.DataComponentPatch.builder()
                    .set(DataComponents.ATTRIBUTE_MODIFIERS, build(List.copyOf(map.entries()))).build();
            if (net.neoforged.neoforge.internal.RegistrationEvents.canModifyComponents()) ((Item) item).modifyDefaultComponentsFrom(patch);
            else ItemComponentFields1201.applyLate((Item) item, patch, "defaultModifiers");
            return;
        }
        PENDING.put((Item) item, List.copyOf(map.entries()));
    }

    /** Mod bus listener of the runtime: every recorded map becomes the item's default {@code attribute_modifiers} component. */
    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        applied = true;
        for (Map.Entry<Item, List<Map.Entry<Attribute, AttributeModifier>>> e : PENDING.entrySet()) {
            ItemAttributeModifiers modifiers = build(e.getValue());
            event.modify(e.getKey(), builder -> builder.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers));
        }
        PENDING.clear();
    }

    static ItemAttributeModifiers build(List<Map.Entry<Attribute, AttributeModifier>> entries) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        for (Map.Entry<Attribute, AttributeModifier> e : entries) {
            builder.add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(e.getKey()), e.getValue(), EquipmentSlotGroup.MAINHAND);
        }
        return builder.build();
    }
}
