package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.MobCategory;

/**
 * Which of the old games' four creature types a mob counts as that has no class of its own there (one the game got later, another mod's, one hosted for
 * another version): its category answers, as its generic view's class says little (a hoglin's is an animal's, a phantom's none).
 */
public final class MobKinds {
    private static final ClassValue<Boolean> VIEW = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return type.getName().startsWith("org.kylebeep.legacyconnector.");
        }
    };

    private MobKinds() {}

    /** Whether the class is a view of the layer's own, neither a class of the old game nor a mod's. */
    public static boolean view(Class<?> type) {
        return VIEW.get(type);
    }

    /** Whether a mob of the category {@code of} counts as the old type {@code asked}; the old games had one type for everything that swims. */
    public static boolean counts(MobCategory asked, MobCategory of) {
        if (asked != MobCategory.WATER_CREATURE) return asked == of;
        return of == MobCategory.WATER_CREATURE || of == MobCategory.WATER_AMBIENT || of == MobCategory.UNDERGROUND_WATER_CREATURE || of == MobCategory.AXOLOTLS;
    }
}
