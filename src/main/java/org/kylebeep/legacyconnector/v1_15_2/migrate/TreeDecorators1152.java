package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/**
 * 1.15's {@code TreeDecorator(type)}: the base class kept the type it was made with in its field {@code type}; since 1.16 a decorator answers it from a
 * method. A mod's decorator made with a type answers that type.
 */
public final class TreeDecorators1152 {
    private static final Map<TreeDecorator, TreeDecoratorType<?>> TYPES = Collections.synchronizedMap(new WeakHashMap<>());

    private TreeDecorators1152() {}

    /** Post hook of {@code super(type)}. */
    public static void made(Object decorator, Object type) {
        if (type != null) TYPES.put((TreeDecorator) decorator, (TreeDecoratorType<?>) type);
    }

    /** {@code decorator.type}, and the body of the {@code type()} a 1.15 decorator does not have; null for one that was made without a type. */
    public static TreeDecoratorType<?> type(Object decorator) {
        return TYPES.get(decorator);
    }

    /** {@code decorator.type} read as a field. */
    public static TreeDecoratorType<?> typeField(TreeDecorator decorator) {
        return type(decorator);
    }

    /** The level of 1.15's {@code place(level, random, logs, leaves, decorations, box)}, from 1.21.1's context. */
    public static net.minecraft.world.level.LevelAccessor level(TreeDecorator.Context context) {
        return (net.minecraft.world.level.LevelAccessor) context.level();
    }
}
