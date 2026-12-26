package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.entity.Entity;

/**
 * {@code Entity.burn(amount)}, gone since 1.17. In 1.15 and older an entity standing in fire took its damage through this method, which mods override to make an
 * entity fire proof or to burn it their own way. Since 1.16 the fire block hurts the entity itself; {@code BaseFireBlockBurns1152Mixin} asks an
 * entity with an override of its own instead. 1.16.5 kept the method, but nothing in its game called it: only the mods' own calls count there.
 */
public final class Fire1152 {
    private Fire1152() {}

    /** Put on a translated entity class that overrides {@code burn} (forward/1.16.5/mc-bridges.tsv): what {@code entity.burn(amount)} of a mod reaches. */
    public interface OwnBurn {
        void burn(int amount);
    }

    /** The same of a mod for 1.15 or older (forward/1.15.2/mc-bridges.tsv): fire burns the entity through it. */
    public interface Burns extends OwnBurn {}

    /** {@code super.burn(amount)}: fire damage, unless the entity does not burn. */
    public static void superBurn(Object self, int amount) {
        if (self instanceof Entity entity && !entity.fireImmune()) entity.hurt(entity.damageSources().inFire(), amount);
    }

    /** {@code entity.burn(amount)}. */
    public static void burn(Entity entity, int amount) {
        if (entity instanceof OwnBurn own) own.burn(amount);
        else superBurn(entity, amount);
    }
}
