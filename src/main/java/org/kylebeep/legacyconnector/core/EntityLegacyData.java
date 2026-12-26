package org.kylebeep.legacyconnector.core;

import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import org.slf4j.LoggerFactory;

/**
 * What 1.7.10 to 1.12.2 mods attached to a vanilla entity (extended properties, capabilities) and the layers keep in its persistent data: each layer
 * puts it there right before the entity is written, and reads it when the entity's stored data was read (see {@code EntityLegacyDataMixin}).
 */
public final class EntityLegacyData {
    private record Keeper(Consumer<Entity> save, Consumer<Entity> load) {}

    private static volatile Keeper[] keepers = {};

    private EntityLegacyData() {}

    public static synchronized void keep(Consumer<Entity> save, Consumer<Entity> load) {
        Keeper[] more = java.util.Arrays.copyOf(keepers, keepers.length + 1);
        more[keepers.length] = new Keeper(save, load);
        keepers = more;
    }

    public static void saving(Entity entity) {
        if (keepers.length == 0 || entity.level() == null || entity.level().isClientSide()) return;
        for (Keeper k : keepers) run(entity, k.save, "save");
    }

    public static void loaded(Entity entity) {
        for (Keeper k : keepers) run(entity, k.load, "load");
    }

    private static volatile java.util.function.BiConsumer<Entity, Entity>[] travels = noTravels();

    @SuppressWarnings("unchecked")
    private static java.util.function.BiConsumer<Entity, Entity>[] noTravels() {
        return new java.util.function.BiConsumer[0];
    }

    /** {@code copy} is told of an entity and its copy in another dimension. */
    public static synchronized void keepTravelling(java.util.function.BiConsumer<Entity, Entity> copy) {
        var more = java.util.Arrays.copyOf(travels, travels.length + 1);
        more[travels.length] = copy;
        travels = more;
    }

    public static void travelled(Entity old, Entity copy) {
        for (var travel : travels) run(copy, c -> travel.accept(old, c), "travel");
    }

    private static void run(Entity entity, Consumer<Entity> call, String what) {
        try {
            call.accept(entity);
        } catch (RuntimeException | LinkageError e) {
            // the entity itself must still be saved
            LoggerFactory.getLogger("LegacyConnector/Entities").warn("Legacy data of {} failed to {}", entity.getType(), what, e);
        }
    }
}
