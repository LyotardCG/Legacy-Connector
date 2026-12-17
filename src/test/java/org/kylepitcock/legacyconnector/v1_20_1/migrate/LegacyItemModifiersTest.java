package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The {@code defaultModifiers} multimap of a 1.20.1 sword or tool ({@link LegacyItemModifiers}). */
class LegacyItemModifiersTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** An item outside registration: the item registry is open only for the constructor call, then is as it was. */
    private static Item item() throws Exception {
        Field frozen = MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        Field intrusive = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        intrusive.setAccessible(true);
        boolean wasFrozen = frozen.getBoolean(BuiltInRegistries.ITEM);
        Object before = intrusive.get(BuiltInRegistries.ITEM);
        frozen.setBoolean(BuiltInRegistries.ITEM, false);
        intrusive.set(BuiltInRegistries.ITEM, new IdentityHashMap<>());
        try {
            return new Item(new Item.Properties());
        } finally {
            intrusive.set(BuiltInRegistries.ITEM, before);
            frozen.setBoolean(BuiltInRegistries.ITEM, wasFrozen);
        }
    }

    @Test
    void aWrittenMapReadsBackUntilTheComponentsAreBuilt() throws Exception {
        Item sword = item();
        assertTrue(LegacyItemModifiers.get(sword).isEmpty(), "a plain item has no modifiers");
        Multimap<Attribute, AttributeModifier> map = LinkedHashMultimap.create();
        map.put(Attributes.ATTACK_DAMAGE.value(), HolderCompat.newModifier(new UUID(3, 4), "Weapon modifier", 5.0, AttributeModifier.Operation.ADD_VALUE));
        map.put(Attributes.LUCK.value(), HolderCompat.newModifier(new UUID(5, 6), "Weapon modifier", 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        LegacyItemModifiers.set(sword, map);
        assertEquals(map.size(), LegacyItemModifiers.get(sword).size());
        assertTrue(LegacyItemModifiers.get(sword).containsKey(Attributes.LUCK.value()));
    }

    /** The component made in the event: registered attributes, main hand, the mod's amounts. */
    @Test
    void theComponentHoldsTheRegisteredAttributesInTheMainHand() {
        AttributeModifier luck = HolderCompat.newModifier(new UUID(7, 8), "Weapon modifier", 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        ItemAttributeModifiers built = LegacyItemModifiers.build(List.of(Map.entry(Attributes.LUCK.value(), luck)));
        assertEquals(1, built.modifiers().size());
        ItemAttributeModifiers.Entry e = built.modifiers().get(0);
        assertTrue(e.attribute().is(Attributes.LUCK.unwrapKey().orElseThrow()), e.attribute().toString());
        assertEquals(EquipmentSlotGroup.MAINHAND, e.slot());
        assertEquals(0.5, e.modifier().amount());
    }
}
