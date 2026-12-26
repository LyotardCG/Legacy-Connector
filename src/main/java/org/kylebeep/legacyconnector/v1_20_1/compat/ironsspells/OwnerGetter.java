package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import net.minecraft.world.entity.LivingEntity;

/**
 * Stands in for {@code OwnerGetter} of older versions, which the owner goals took. They take a {@code Supplier} now, which a lambda compiled for this
 * interface cannot be (it has only the method below, not {@code Object get()}): {@link IronsSpellsCompat#owner} wraps it.
 */
@FunctionalInterface
public interface OwnerGetter {
    LivingEntity get();
}
