package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;

/**
 * 1.16's {@code MemoryModuleType.VISIBLE_LIVING_ENTITIES} held a {@code List<LivingEntity>}: the nearby living entities the mob can see, nearest first.
 * 1.17 replaced it with {@code NEAREST_VISIBLE_LIVING_ENTITIES} (the field is renamed to it, {@code forward/1.16.5/mc-fields.tsv}), which holds a
 * {@link NearestVisibleLivingEntities}. A 1.16 mod's brain calls ({@code forward/1.16.5/mc-calls.tsv}) go through here: a read of that memory answers
 * the list 1.16 kept (the entities the value finds, in its order), and a list the mod writes is stored as a value that finds exactly those entities,
 * so the game's own behaviours still read the type they expect. Every other memory is passed through.
 */
public final class Memories1165 {
    private Memories1165() {}

    private static boolean visible(MemoryModuleType<?> type) {
        return type == MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES;
    }

    /** The 1.16 list a value of the memory stands for. */
    static List<LivingEntity> asList(NearestVisibleLivingEntities value) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : value.findAll(e -> true)) out.add(e);
        return out;
    }

    /** The memory's value for a list a 1.16 mod wrote (already the visible ones: no further sight test). */
    @SuppressWarnings("unchecked")
    static Object fromLegacy(Object value) {
        if (value instanceof List<?> list) return new Listed((List<LivingEntity>) list);
        return value;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional getMemory(Brain<?> brain, MemoryModuleType type) {
        Optional value = brain.getMemory(type);
        if (!visible(type)) return value;
        return value.map(v -> v instanceof NearestVisibleLivingEntities n ? asList(n) : v);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void setMemory(Brain<?> brain, MemoryModuleType type, Object value) {
        Object stored = visible(type) ? fromLegacy(value) : value;
        ((Brain) brain).setMemory(type, stored); // the value form (an Object is no Optional to the compiler)
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void setMemory(Brain<?> brain, MemoryModuleType type, Optional value) {
        Optional stored = visible(type) && value != null ? value.map(Memories1165::fromLegacy) : value;
        ((Brain) brain).setMemory(type, stored); // the Optional form
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void setMemoryWithExpiry(Brain<?> brain, MemoryModuleType type, Object value, long timeToLive) {
        brain.setMemoryWithExpiry(type, visible(type) ? fromLegacy(value) : value, timeToLive);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean isMemoryValue(Brain<?> brain, MemoryModuleType type, Object value) {
        if (!visible(type)) return brain.isMemoryValue(type, value);
        Optional<Object> read = getMemory(brain, type);
        return read.isPresent() && Objects.equals(read.get(), value);
    }

    /** A value of the memory that finds exactly the listed entities (a 1.16 mod's own sight test already chose them), in the list's order. */
    static final class Listed extends NearestVisibleLivingEntities {
        private final List<LivingEntity> entities;

        Listed(List<LivingEntity> entities) {
            super(null, List.of()); // the owner is only asked by the sight test, which this value does not use
            this.entities = List.copyOf(entities);
        }

        @Override
        public Optional<LivingEntity> findClosest(Predicate<LivingEntity> predicate) {
            for (LivingEntity e : entities) if (predicate.test(e)) return Optional.of(e);
            return Optional.empty();
        }

        @Override
        public Iterable<LivingEntity> findAll(Predicate<LivingEntity> predicate) {
            return entities.stream().filter(predicate).toList();
        }

        @Override
        public Stream<LivingEntity> find(Predicate<LivingEntity> predicate) {
            return entities.stream().filter(predicate);
        }

        @Override
        public boolean contains(LivingEntity entity) {
            return entities.contains(entity);
        }

        @Override
        public boolean contains(Predicate<LivingEntity> predicate) {
            for (LivingEntity e : entities) if (predicate.test(e)) return true;
            return false;
        }
    }
}
