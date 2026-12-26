package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.google.common.collect.MapMaker;
import com.google.common.collect.Multimap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HolderCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyAttributeModifier1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MiddleCompat;

/**
 * Attribute modifiers of 1.13.2 to 1.15.2, read in those versions' own classes. A modifier had a flag, {@code setSerialize}, true by default, and
 * {@code SharedMonsterAttributes.saveAttribute} wrote every modifier of the entity whose flag was true. 1.16 asks where the modifier is added instead:
 * {@code addPermanentModifier} is saved, {@code addTransientModifier} is not. So {@code addModifier} chooses by the flag.
 *
 * <p>As in the old {@code addModifier}, a modifier whose id the attribute has already is refused with an {@code IllegalArgumentException}, also when the
 * save brought it back; the mods look for it or remove it first. A player who respawns or returns from the End has none of the old player's modifiers, in
 * 1.15.2 and in 1.21.1 ({@code ServerPlayer.restoreFrom}).
 *
 * <p>The flag is read when the modifier is added. In the old game it was read when the entity was saved: a mod that changed it on a modifier already added
 * is not followed.
 */
public final class Modifiers1152 {
    /** Modifiers with the flag false, by identity (the modifier is a record now and has no place for it); weak: a modifier the mod dropped goes. */
    private static final Map<AttributeModifier, Boolean> NOT_SAVED = new MapMaker().weakKeys().makeMap();

    private Modifiers1152() {}

    /** {@code modifier.setSerialize(save)}, on a modifier or, in the constructor of a mod's own modifier class, on that object: it returned the modifier itself. */
    public static AttributeModifier setSerialize(Object modifier, boolean save) {
        LegacyAttributeModifier1201 own = own(modifier);
        if (own != null) {
            own.legacyconnector$setSerialize(save);
            return LegacyAttributeModifier1201.modifier(modifier);
        }
        AttributeModifier m = (AttributeModifier) modifier;
        if (save) NOT_SAVED.remove(m);
        else NOT_SAVED.put(m, Boolean.TRUE);
        return m;
    }

    /** {@code modifier.isSerializable()}. */
    public static boolean isSerializable(Object modifier) {
        LegacyAttributeModifier1201 own = own(modifier);
        return own != null ? own.isSerializable() : !NOT_SAVED.containsKey((AttributeModifier) modifier);
    }

    private static LegacyAttributeModifier1201 own(Object modifier) {
        return modifier instanceof LegacyAttributeModifier1201 own ? own : LegacyAttributeModifier1201.source((AttributeModifier) modifier);
    }

    /** {@code attributeInstance.addModifier(modifier)}. */
    public static void addModifier(AttributeInstance instance, AttributeModifier modifier) {
        if (isSerializable(modifier)) LegacyAttributeModifier1201.addPermanent(instance, modifier);
        else LegacyAttributeModifier1201.addTransient(instance, modifier);
    }

    /** {@code attributes.addAttributeModifiers(byName)}: each one takes the place of a modifier with its id; an attribute the entity lacks is skipped. */
    public static void addModifiers(AttributeMap attributes, Multimap<?, ?> modifiers) {
        for (Map.Entry<Holder<Attribute>, AttributeModifier> e : MiddleCompat.attributeHolderKeys(modifiers).entries()) {
            AttributeInstance instance = attributes.getInstance(e.getKey());
            if (instance == null) continue;
            instance.removeModifier(e.getValue().id());
            addModifier(instance, e.getValue());
        }
    }

    /** {@code new AttributeModifier(name, amount, operation)}: a random id, so an entity can have two of the same name. */
    public static AttributeModifier named(String name, double amount, AttributeModifier.Operation operation) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        UUID id = new UUID(random.nextLong() & 0xFFFFFFFFFFFF0FFFL | 0x4000L, random.nextLong() & 0x3FFFFFFFFFFFFFFFL | Long.MIN_VALUE); // Mth.createInsecureUUID(Random)
        return HolderCompat.newModifier(id, name, amount, operation);
    }
}
