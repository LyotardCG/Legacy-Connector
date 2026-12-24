package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LootCompat;

/**
 * Forward stage A0 (1.15.2), loot tables: 1.15 registered conditions and functions as serializers holding their name and class, and gave a loot
 * context the block position ({@code BLOCK_POS}, a {@link BlockPos}) where 1.16 gives the origin ({@code ORIGIN}, a {@link Vec3}).
 * <ul>
 *   <li>{@code LootItemConditions.register(serializer)} / {@code LootItemFunctions.register(serializer)}: a 1.21.1 type over the serializer's JSON
 *       reader ({@link LootCompat}), registered under the serializer's name; the condition or function class then answers it from {@code getType()}
 *       (mc-defaults.tsv: 1.15 classes do not declare it).</li>
 *   <li>{@code LootContextParams.BLOCK_POS} reads as {@code ORIGIN} (mc-fields.tsv), so the parameter sets and validation see the parameter the game
 *       fills; a 1.15 jar's reads of it answer the block position, its writes take one (a 1.15 jar has no other use of ORIGIN).</li>
 * </ul>
 */
public final class Loot1152 {
    private static final Map<Class<?>, LootItemConditionType> CONDITION_TYPES = new ConcurrentHashMap<>();
    private static final Map<Class<?>, LootItemFunctionType<?>> FUNCTION_TYPES = new ConcurrentHashMap<>();

    private Loot1152() {}

    /** 1.15's {@code LootItemConditions.register(serializer)}. */
    public static void registerCondition(LegacyConditionSerializer1152<?> serializer) {
        LootItemConditionType type = LootCompat.registerCondition(serializer.getName().toString(), serializer);
        CONDITION_TYPES.put(serializer.getPredicateClass(), type);
    }

    /** 1.15's {@code LootItemFunctions.register(serializer)}. */
    public static void registerFunction(LegacyFunctionSerializer1152<?> serializer) {
        LootItemFunctionType<?> type = LootCompat.registerFunction(serializer.getName().toString(), serializer);
        FUNCTION_TYPES.put(serializer.getFunctionClass(), type);
    }

    /** {@code getType()} of a 1.15 condition class: the type registered over its serializer (the class or a super class of it). */
    public static LootItemConditionType conditionType(Object condition) {
        for (Class<?> c = condition.getClass(); c != null; c = c.getSuperclass()) {
            LootItemConditionType type = CONDITION_TYPES.get(c);
            if (type != null) return type;
        }
        throw new IllegalStateException("The 1.15 loot condition " + condition.getClass().getName() + " has no registered serializer");
    }

    /** {@code getType()} of a 1.15 function class. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static LootItemFunctionType functionType(Object function) {
        for (Class<?> c = function.getClass(); c != null; c = c.getSuperclass()) {
            LootItemFunctionType<?> type = FUNCTION_TYPES.get(c);
            if (type != null) return type;
        }
        throw new IllegalStateException("The 1.15 loot function " + function.getClass().getName() + " has no registered serializer");
    }

    /** A value read for a 1.15 jar: ORIGIN stands for 1.15's BLOCK_POS, so its position is the block it is in. */
    private static Object read(LootContextParam<?> param, Object value) {
        return param == LootContextParams.ORIGIN && value instanceof Vec3 v ? BlockPos.containing(v) : value;
    }

    /** A value written by a 1.15 jar: a block position for BLOCK_POS (ORIGIN) becomes the block's centre, as 1.16's own block drops give it. */
    private static Object write(LootContextParam<?> param, Object value) {
        return param == LootContextParams.ORIGIN && value instanceof BlockPos pos ? Vec3.atCenterOf(pos) : value;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Object getParam(LootContext context, LootContextParam param) {
        return read(param, context.getParam(param));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Object getParamOrNull(LootContext context, LootContextParam param) {
        return read(param, context.getParamOrNull(param));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static LegacyLootContextBuilder1192 withParameter(LegacyLootContextBuilder1192 builder, LootContextParam param, Object value) {
        return builder.withParameter(param, write(param, value));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static LegacyLootContextBuilder1192 withOptionalParameter(LegacyLootContextBuilder1192 builder, LootContextParam param, Object value) {
        return builder.withOptionalParameter(param, write(param, value));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Object getParameter(LegacyLootContextBuilder1192 builder, LootContextParam param) {
        return read(param, builder.getParameter(param));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Object getOptionalParameter(LegacyLootContextBuilder1192 builder, LootContextParam param) {
        return read(param, builder.getOptionalParameter(param));
    }
}
