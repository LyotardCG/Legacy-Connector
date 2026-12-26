package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.lang.invoke.MethodHandle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.util.OwnMethods;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182;

/**
 * A mod's tree feature that extends the game's {@code TreeFeature} and has its own {@code doPlace}: private in the game, opened and overridden by mods
 * whose trees have their own shapes. 1.17 to 1.18.2 passed {@code (level, Random, pos, logs, leaves, config)}, 1.19 to 1.19.4
 * {@code (level, RandomSource, pos, roots, logs, leaves, config)}, each block through its setter; 1.20 made the leaves' setter a {@code FoliageSetter},
 * so 1.21.1's {@code place} calls the game's own method and grows the tree of the configuration instead. {@code place} is otherwise the same in 1.18.2,
 * 1.19.2 and 1.21.1 (1.18.2 had no roots), so only that one call is answered (TreeOwnDoPlaceLegacy1192Mixin). 1.16's shape, which places its blocks
 * itself, is {@code Trees1165}'s.
 */
public final class OwnTrees1192 {
    private OwnTrees1192() {
    }

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Worldgen");
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    /** Written out: a class constant here would load the game's classes with this one, before mixins may apply to them. */
    private static final String FEATURE = "net.minecraft.world.level.levelgen.feature.TreeFeature", LEVEL = "(Lnet/minecraft/world/level/WorldGenLevel;",
            POS = "Lnet/minecraft/core/BlockPos;", SETTER = "Ljava/util/function/BiConsumer;",
            CONFIG = "Lnet/minecraft/world/level/levelgen/feature/configurations/TreeConfiguration;)Z",
            WITHOUT_ROOTS = LEVEL + "Ljava/util/Random;" + POS + SETTER + SETTER + CONFIG,
            WITH_ROOTS = LEVEL + "Lnet/minecraft/util/RandomSource;" + POS + SETTER + SETTER + SETTER + CONFIG;

    /** A mod's own method and whether it takes the roots' setter (1.19). */
    public record Own(MethodHandle handle, boolean roots) {
    }

    private static final ClassValue<java.util.Optional<Own>> OWN = new ClassValue<>() {
        @Override
        protected java.util.Optional<Own> computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Object.class && !c.getName().equals(FEATURE); c = c.getSuperclass()) {
                for (String desc : new String[] {WITH_ROOTS, WITHOUT_ROOTS}) {
                    MethodHandle m = OwnMethods.own(c, s -> !s.isAbstract() && s.name().equals("doPlace") && s.desc().equals(desc));
                    if (m != null) return java.util.Optional.of(new Own(m, desc.equals(WITH_ROOTS)));
                }
            }
            return java.util.Optional.empty();
        }
    };

    /** The {@code doPlace} of 1.17 to 1.19.4 a mod's tree feature declares (the nearest one), or null. */
    public static Own of(Class<?> type) {
        return OWN.get(type).orElse(null);
    }

    /**
     * Grows the mod's tree through the game's setters, which record each block and place it. A throwing tree is logged once per class and counts as not
     * grown (world generation never throws; the old game would have stopped here).
     */
    public static boolean place(Own own, Object feature, Object level, RandomSource random, BlockPos pos, BiConsumer<BlockPos, BlockState> roots,
            BiConsumer<BlockPos, BlockState> logs, BiConsumer<BlockPos, BlockState> leaves, Object config) {
        try {
            return (boolean) (own.roots() ? OwnMethods.invoke(own.handle(), feature, level, random, pos, roots, logs, leaves, config)
                    : OwnMethods.invoke(own.handle(), feature, level, Random1182.random(random), pos, logs, leaves, config));
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(feature.getClass().getName())) LOG.error("tree feature {} failed to grow a tree at {}", feature.getClass().getName(), pos, e);
            return false;
        }
    }
}
