package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiddleCompat;

/**
 * Entities of Minecraft 1.15.2 on 1.21.1 ({@code forward/1.15.2/mc-calls.tsv}). 1.15 built an entity's attribute map while the entity was constructed:
 * {@code LivingEntity}'s constructor called the overridable {@code registerAttributes()}, where a mod registered its attributes
 * ({@code getAttributes().registerAttribute(ATTACK_DAMAGE)}) and set base values. 1.16 moved the attributes into a per-type supplier made before any
 * entity exists; an attribute the supplier lacks has no instance.
 */
public final class Mobs1152 {
    private Mobs1152() {}

    /**
     * {@code attributeMap.registerAttribute(attribute)}: 1.21.1 maps hold exactly the attributes of the type's supplier, so this answers the existing
     * instance (null when the supplier does not have the attribute, which the mod then cannot set either).
     */
    public static AttributeInstance registerAttribute(AttributeMap map, Attribute attribute) {
        return MiddleCompat.mapGetInstance(map, attribute);
    }

    private static final java.util.Set<Object> REGISTERED = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));

    /**
     * True the first time it is asked for an entity: the loader ({@code Attributes1152Pass}) calls a 1.15 entity's {@code registerAttributes()} at the end
     * of its constructors when this answers true, so the innermost constructor runs it once, as 1.15's {@code LivingEntity} constructor did.
     */
    public static boolean attributesOnce(Object entity) {
        return REGISTERED.add(entity);
    }

    /** {@code super.registerAttributes()}: the game class's attributes come from the type's supplier now; nothing to register. */
    public static void registerAttributes(Object entity) {}
}
