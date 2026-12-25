package org.kylepitcock.legacyconnector.v1_7_10.entity;

import java.util.Collections;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleType;
import virtuoel.pehkui.api.ScaleTypes;

/** Loaded reflectively by {@link EntitySizes1710} only when the optional Pehkui mod is present. */
public final class PehkuiEntitySizes1710 {
    /** Entities whose eye height a legacy mod set explicitly (otherwise it follows the entity height). */
    private static final Set<Entity> EXPLICIT_EYE = Collections.newSetFromMap(new com.google.common.collect.MapMaker().weakKeys().<Entity, Boolean>makeMap()); // identity: client and server copies share an id

    private PehkuiEntitySizes1710() {}

    public static void setSize(Entity entity, float width, float height) {
        EntityDimensions own = entity.getType().getDimensions();
        if (own.width <= 0 || own.height <= 0) return;
        float h = height / own.height;
        set(ScaleTypes.HITBOX_WIDTH, entity, width / own.width);
        set(ScaleTypes.HITBOX_HEIGHT, entity, h);
        // 1.7.10's setSize only changed the hitbox; a mod that draws a bigger or smaller body scales its own model in its renderer (Fisk's shrink and
        // grow powers through their player render translation hook). Scaling the model here as well drew a 5x giant 25 times as big, and a flying
        // hero's 0.6 x 0.6 hitbox squashed the body (#151), so the model scale is left alone.
        if (!EXPLICIT_EYE.contains(entity)) set(ScaleTypes.EYE_HEIGHT, entity, h);
    }

    public static void setEyeHeight(Entity entity, float eye) {
        // 1.20.1 keeps no eye height with the type: the entity's own one is what it answers now without Pehkui's scale
        float own = entity.getEyeHeight() / virtuoel.pehkui.util.ScaleUtils.getEyeHeightScale(entity);
        if (own <= 0) return;
        float scale = eye / own;
        if (Math.abs(scale - 1.0F) < 1.0E-4F) EXPLICIT_EYE.remove(entity);
        else EXPLICIT_EYE.add(entity);
        set(ScaleTypes.EYE_HEIGHT, entity, scale);
    }

    private static void set(ScaleType type, Entity entity, float value) {
        if (Math.abs(value - 1.0F) < 1.0E-4F) value = 1.0F;
        ScaleData data = type.getScaleData(entity);
        if (Math.abs(data.getTargetScale() - value) < 1.0E-5F && Math.abs(data.getScale() - value) < 1.0E-5F) return;
        data.setPersistence(Boolean.FALSE);
        data.setScaleTickDelay(0);
        data.setScale(value);
        data.setTargetScale(value);
    }
}
