package org.kylebeep.legacyconnector.fabric.v1_20_1;

import com.google.common.collect.Multimap;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import org.kylebeep.legacyconnector.v1_20_1.migrate.AttributeSlots1201;

/**
 * Fabric API's {@code ModifyItemAttributeModifiersCallback}, removed in 1.20.5: changes a stack's attribute modifiers whenever the game asks for them, slot
 * by slot. It runs in NeoForge's event of the same purpose, once per slot 1.20.1 had.
 */
@FunctionalInterface
public interface ItemAttributeCallback {
    Event<ItemAttributeCallback> EVENT = Hook.create();

    void modifyAttributeModifiers(ItemStack stack, EquipmentSlot slot, Multimap<Attribute, AttributeModifier> attributeModifiers);

    /** The event; NeoForge's is listened to from the moment a mod first names this one. */
    final class Hook {
        private Hook() {}

        static Event<ItemAttributeCallback> create() {
            Event<ItemAttributeCallback> event = EventFactory.createArrayBacked(ItemAttributeCallback.class, callbacks -> (stack, slot, modifiers) -> {
                for (ItemAttributeCallback callback : callbacks) callback.modifyAttributeModifiers(stack, slot, modifiers);
            });
            NeoForge.EVENT_BUS.addListener(ItemAttributeModifierEvent.class, e -> AttributeSlots1201.modify(e,
                    (slot, modifiers) -> event.invoker().modifyAttributeModifiers(e.getItemStack(), slot, modifiers)));
            return event;
        }
    }
}
