package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.function.Predicate;
import net.minecraft.world.entity.ai.village.poi.PoiType;

/**
 * Implemented by a mod point type subclass that overrides 1.16-1.18's {@code PoiType.getPredicate()} (the record of 1.19 has no predicate): the job site
 * predicates of a profession working at the type ask it ({@link Villagers1182#predicate}).
 */
public interface LegacyPoiPredicate {
    Predicate<PoiType> getPredicate();
}
