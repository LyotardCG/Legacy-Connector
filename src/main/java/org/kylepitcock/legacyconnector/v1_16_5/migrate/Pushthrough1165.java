package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.world.entity.Entity;

/**
 * 1.16's {@code Entity.pushthrough}: how much of a collision push the entity lets through ({@code push(Entity)} scaled both pushes by
 * {@code 1 - pushthrough}; 0 = all, 1 = none). 1.17 removed the field. The {@code $get$}/{@code $set$} rows of {@code forward/1.16.5/mc-calls.tsv}
 * keep the value per entity, and {@code mixin/mixinextras/EntityPushthrough1165Mixin} scales the push by it as 1.16 did. Both sides.
 */
public final class Pushthrough1165 {
    private Pushthrough1165() {}

    private static final Map<Entity, Float> VALUES = new MapMaker().weakKeys().makeMap();

    public static float get(Entity entity) {
        if (entity == null || VALUES.isEmpty()) return 0.0F;
        Float v = VALUES.get(entity);
        return v == null ? 0.0F : v;
    }

    public static void set(Entity entity, float value) {
        if (entity == null) return;
        if (value == 0.0F) VALUES.remove(entity);
        else VALUES.put(entity, value);
    }

    /** The factor 1.16's {@code push(Entity)} applied to the push of an entity that has a push-through value. */
    public static double scale(Entity entity) {
        return 1.0 - get(entity);
    }
}
