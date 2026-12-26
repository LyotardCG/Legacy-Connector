package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.function.Predicate;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTestType;

/**
 * Forge 31's {@code OreConfiguration.Predicates.create(name, id, predicate)}: a mod's own ore filler (end stone), an enum constant then. The ores of 1.15
 * mods join the biomes as objects, so the predicate itself is asked; it cannot be written as data (the type is the always-true test's).
 */
public final class PredicateRuleTest1152 extends RuleTest {
    private final String name;
    private final Predicate<BlockState> predicate;

    private PredicateRuleTest1152(String name, Predicate<BlockState> predicate) {
        this.name = name;
        this.predicate = predicate;
    }

    public static RuleTest create(String constant, String name, Predicate<BlockState> predicate) {
        PredicateRuleTest1152 made = new PredicateRuleTest1152(name, predicate);
        BY_NAME.put(name, made);
        return made;
    }

    private static final java.util.Map<String, RuleTest> BY_NAME = new java.util.concurrent.ConcurrentHashMap<>();

    /** {@code Predicates.byName(name)}: the game's two and what mods added (Forge put a new constant into the same map), null for another name. */
    public static RuleTest byName(String name) {
        return switch (name) {
            case "natural_stone" -> org.kylebeep.legacyconnector.v1_17_1.world.OrePredicates1171.NATURAL_STONE;
            case "netherrack" -> org.kylebeep.legacyconnector.v1_17_1.world.OrePredicates1171.NETHERRACK;
            case null -> null;
            default -> BY_NAME.get(name);
        };
    }

    /** {@code Predicates.getName()}, the name {@link #byName} finds it by. A rule test that is no 1.15 filler has none. */
    public static String getName(RuleTest filler) {
        if (filler == org.kylebeep.legacyconnector.v1_17_1.world.OrePredicates1171.NATURAL_STONE) return "natural_stone";
        if (filler == org.kylebeep.legacyconnector.v1_17_1.world.OrePredicates1171.NETHERRACK) return "netherrack";
        if (filler instanceof PredicateRuleTest1152 own) return own.name;
        throw new IllegalArgumentException("Not an ore filler of 1.15: " + filler);
    }

    @Override
    public boolean test(BlockState state, RandomSource random) {
        return state != null && predicate.test(state);
    }

    @Override
    protected RuleTestType<?> getType() {
        return RuleTestType.ALWAYS_TRUE_TEST;
    }

    @Override
    public String toString() {
        return "PredicateRuleTest1152[" + name + "]";
    }
}
