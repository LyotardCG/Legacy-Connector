package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.Multimap;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What legacy injections into the put-back {@code getAttributeModifiers(slot)} change reaches NeoForge's {@code ItemAttributeModifierEvent} for that slot
 * only, after the other listeners, whose modifiers stay.
 */
class AttributeSlots1201Test {
    @BeforeAll
    static void bootstrapMinecraft() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(
                java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static AttributeModifier mod(String id, double v) {
        return new AttributeModifier(ResourceLocation.fromNamespaceAndPath("test", id), v, AttributeModifier.Operation.ADD_VALUE);
    }

    /** A sword's own modifiers (the item's component, which a bare bootstrap does not bind). */
    private static ItemAttributeModifiers swordDefaults() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, mod("sword_damage", 5), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, mod("sword_speed", -2.4), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Test
    void whatTheInjectionAddsComesInForItsSlotAndOtherListenersStay() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemAttributeModifierEvent event = new ItemAttributeModifierEvent(sword, swordDefaults());
        // another mod's listener ran before ours
        AttributeModifier other = mod("other_mod", 2);
        event.addModifier(Attributes.ARMOR, other, EquipmentSlotGroup.ANY);
        int before = event.getModifiers().size();
        // the legacy injection added an attack bonus for the main hand
        Multimap<Attribute, AttributeModifier> had = AttributeSlots1201.forSlot(event.getModifiers(), EquipmentSlot.MAINHAND);
        Multimap<Attribute, AttributeModifier> has = com.google.common.collect.ArrayListMultimap.create(had);
        AttributeModifier bonus = mod("infusion", 3);
        has.put(Attributes.ATTACK_DAMAGE.value(), bonus);
        AttributeSlots1201.apply(event, EquipmentSlot.MAINHAND, had, has);
        List<ItemAttributeModifiers.Entry> after = event.getModifiers();
        assertEquals(before + 1, after.size());
        assertTrue(after.stream().anyMatch(e -> e.modifier().equals(other) && e.slot() == EquipmentSlotGroup.ANY), "the other mod's modifier stays");
        assertTrue(after.stream().anyMatch(e -> e.modifier().equals(bonus) && e.slot() == EquipmentSlotGroup.MAINHAND));
        assertFalse(AttributeSlots1201.forSlot(after, EquipmentSlot.OFFHAND).containsValue(bonus), "only in its slot");
    }

    @Test
    void whatTheInjectionRemovesGoesAndAnUnchangedAnswerChangesNothing() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemAttributeModifierEvent event = new ItemAttributeModifierEvent(sword, swordDefaults());
        List<ItemAttributeModifiers.Entry> start = List.copyOf(event.getModifiers());
        Multimap<Attribute, AttributeModifier> had = AttributeSlots1201.forSlot(event.getModifiers(), EquipmentSlot.MAINHAND);
        AttributeSlots1201.apply(event, EquipmentSlot.MAINHAND, had, com.google.common.collect.ArrayListMultimap.create(had));
        assertEquals(start, event.getModifiers());
        Multimap<Attribute, AttributeModifier> has = com.google.common.collect.ArrayListMultimap.create(had);
        has.removeAll(Attributes.ATTACK_SPEED.value());
        AttributeSlots1201.apply(event, EquipmentSlot.MAINHAND, had, has);
        assertTrue(event.getModifiers().stream().noneMatch(e -> e.attribute().is(Attributes.ATTACK_SPEED)));
        assertTrue(event.getModifiers().stream().anyMatch(e -> e.attribute().is(Attributes.ATTACK_DAMAGE)));
    }
}
