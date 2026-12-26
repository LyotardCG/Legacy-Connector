package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import com.google.common.collect.Multimap;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HolderCompat;

/** Stands in for {@code SimpleAttributeSpellBook} of 1.20.1: a spell book that gives attributes while it is worn. The rarity had no effect there either. */
public class SimpleAttributeSpellBook extends SpellBook {
    public SimpleAttributeSpellBook(int slots, SpellRarity rarity, Attribute attribute, double value) {
        super(slots);
        withAttribute(HolderCompat.holder(attribute), value);
    }

    public SimpleAttributeSpellBook(int slots, SpellRarity rarity, Attribute attribute, double value, double mana) {
        super(slots);
        withSpellbookAttributes(new AttributeContainer(HolderCompat.holder(attribute), value, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.MAX_MANA, mana, AttributeModifier.Operation.ADD_VALUE));
    }

    public SimpleAttributeSpellBook(int slots, SpellRarity rarity, Multimap<Attribute, AttributeModifier> attributes) {
        super(slots);
        withSpellbookAttributes(IronsSpellsCompat.containers(IronsSpellsCompat.entries(attributes)));
    }

    public SimpleAttributeSpellBook(int slots, SpellRarity rarity, Multimap<Attribute, AttributeModifier> attributes, Item.Properties properties) {
        super(slots, properties);
        withSpellbookAttributes(IronsSpellsCompat.containers(IronsSpellsCompat.entries(attributes)));
    }
}
