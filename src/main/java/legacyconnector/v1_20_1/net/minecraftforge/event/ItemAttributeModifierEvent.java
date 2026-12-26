package legacyconnector.v1_20_1.net.minecraftforge.event;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multimaps;
import java.util.Collection;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/** Forge 1.16.5 to 1.20.1's event for the modifiers of a stack in one slot (NeoForge's is for the stack); posted by {@code AttributeSlots1201.postForge}. */
public class ItemAttributeModifierEvent extends Event {
    private final ItemStack stack;
    private final EquipmentSlot slotType;
    private final Multimap<Attribute, AttributeModifier> originalModifiers;
    private Multimap<Attribute, AttributeModifier> unmodifiableModifiers;
    private Multimap<Attribute, AttributeModifier> modifiableModifiers;

    public ItemAttributeModifierEvent(ItemStack stack, EquipmentSlot slotType, Multimap<Attribute, AttributeModifier> modifiers) {
        this.stack = stack;
        this.slotType = slotType;
        this.unmodifiableModifiers = this.originalModifiers = modifiers;
    }

    /** Read-only, with the changes made so far once there are any. */
    public Multimap<Attribute, AttributeModifier> getModifiers() {
        return unmodifiableModifiers;
    }

    public Multimap<Attribute, AttributeModifier> getOriginalModifiers() {
        return originalModifiers;
    }

    private Multimap<Attribute, AttributeModifier> getModifiableMap() {
        if (modifiableModifiers == null) {
            modifiableModifiers = HashMultimap.create(originalModifiers);
            unmodifiableModifiers = Multimaps.unmodifiableMultimap(modifiableModifiers);
        }
        return modifiableModifiers;
    }

    public boolean addModifier(Attribute attribute, AttributeModifier modifier) {
        Multimap<Attribute, AttributeModifier> map = getModifiableMap();
        return find(map, attribute, modifier) == null && map.put(attribute, modifier);
    }

    public boolean removeModifier(Attribute attribute, AttributeModifier modifier) {
        Multimap<Attribute, AttributeModifier> map = getModifiableMap();
        AttributeModifier there = find(map, attribute, modifier);
        return there != null && map.remove(attribute, there);
    }

    /** Up to 1.20.1 two modifiers with the same id were equal, whatever they did; 1.21.1's compare everything. */
    private static AttributeModifier find(Multimap<Attribute, AttributeModifier> map, Attribute attribute, AttributeModifier modifier) {
        for (AttributeModifier m : map.get(attribute)) if (m.id().equals(modifier.id())) return m;
        return null;
    }

    public Collection<AttributeModifier> removeAttribute(Attribute attribute) {
        return getModifiableMap().removeAll(attribute);
    }

    public void clearModifiers() {
        getModifiableMap().clear();
    }

    public EquipmentSlot getSlotType() {
        return slotType;
    }

    public ItemStack getItemStack() {
        return stack;
    }
}
