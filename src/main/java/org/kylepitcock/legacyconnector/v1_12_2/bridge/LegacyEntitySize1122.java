package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent;

/**
 * Applies 1.12.2 entity size and eye-height writes ({@code Entity.setSize}, {@code entity.width}, {@code entity.height},
 * {@code player.eyeHeight}) on non-host (vanilla/modern) entities through NeoForge's native {@link EntityEvent.Size}.
 * <p>
 * 1.12.2 resizing mods (LucraftCore / PymTech, etc.) mutate those fields directly on players and mobs every tick; without
 * routing them into {@link Entity#refreshDimensions()}, 1.21.1 keeps the entity's default {@link EntityDimensions} and
 * overwrites any bounding-box edit on the next position update.
 */
public final class LegacyEntitySize1122 {
    private static final float EPS = 1e-4f;
    private static final float RESET_EPS = 1e-3f;
    private static final AtomicBoolean INSTALLED = new AtomicBoolean();
    private static final Map<Entity, Override> OVERRIDES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Boolean> REFRESHING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final class Override {
        float width;
        float height;
        float eyeHeight;
    }

    private LegacyEntitySize1122() {}

    private static void ensureInstalled() {
        if (INSTALLED.compareAndSet(false, true)) {
            MinecraftForge.EVENT_BUS.addListener((EntityEvent.Size e) -> onEntitySize(e));
        }
    }

    public static void setSize(Entity entity, float width, float height) {
        if (entity == null || width <= 0.0f || height <= 0.0f) return;
        ensureInstalled();
        Override ov = getOrCreate(entity);
        ov.width = width;
        ov.height = height;
        applyOrClear(entity, ov);
    }

    public static void setWidth(Entity entity, float width) {
        if (entity == null || width <= 0.0f) return;
        ensureInstalled();
        Override ov = getOrCreate(entity);
        ov.width = width;
        applyOrClear(entity, ov);
    }

    public static void setHeight(Entity entity, float height) {
        if (entity == null || height <= 0.0f) return;
        ensureInstalled();
        Override ov = getOrCreate(entity);
        ov.height = height;
        applyOrClear(entity, ov);
    }

    public static void setEyeHeight(Entity entity, float eyeHeight) {
        if (entity == null || eyeHeight <= 0.0f) return;
        ensureInstalled();
        Override ov = getOrCreate(entity);
        ov.eyeHeight = eyeHeight;
        applyOrClear(entity, ov);
    }

    private static Override getOrCreate(Entity entity) {
        synchronized (OVERRIDES) {
            return OVERRIDES.computeIfAbsent(entity, k -> new Override());
        }
    }

    private static void applyOrClear(Entity entity, Override ov) {
        EntityDimensions base = entity.getType().getDimensions();
        float w = ov.width > 0.0f ? ov.width : base.width;
        float h = ov.height > 0.0f ? ov.height : base.height;
        boolean widthDefault = Math.abs(w - base.width) < RESET_EPS;
        boolean heightDefault = Math.abs(h - base.height) < RESET_EPS;
        boolean eyeDefault = ov.eyeHeight <= 0.0f; // 1.20.1: the type has no base eye height (the entity computes it per pose)
        if (widthDefault && heightDefault && eyeDefault) {
            boolean removed;
            synchronized (OVERRIDES) {
                removed = OVERRIDES.remove(entity) != null;
            }
            if (removed && (Math.abs(entity.getBbWidth() - base.width) > EPS || Math.abs(entity.getBbHeight() - base.height) > EPS)) {
                refresh(entity);
            }
            return;
        }
        boolean changed = Math.abs(entity.getBbWidth() - w) > EPS
                || Math.abs(entity.getBbHeight() - h) > EPS
                || (ov.eyeHeight > 0.0f && Math.abs(entity.getEyeHeight() - ov.eyeHeight) > EPS);
        if (changed) refresh(entity);
    }

    private static void refresh(Entity entity) {
        if (Boolean.TRUE.equals(REFRESHING.get())) return;
        REFRESHING.set(Boolean.TRUE);
        try {
            entity.refreshDimensions();
        } finally {
            REFRESHING.set(Boolean.FALSE);
        }
    }

    static void onEntitySize(EntityEvent.Size event) {
        Override ov;
        synchronized (OVERRIDES) {
            ov = OVERRIDES.get(event.getEntity());
        }
        if (ov == null) return;
        EntityDimensions current = event.getNewSize();
        float w = ov.width > 0.0f ? ov.width : current.width;
        float h = ov.height > 0.0f ? ov.height : current.height;
        float currentEye = event.getNewEyeHeight();
        float eye = ov.eyeHeight > 0.0f
                ? ov.eyeHeight
                : (current.height > EPS ? currentEye * (h / current.height) : currentEye);
        event.setNewSize(EntityDimensions.scalable(w, h));
        event.setNewEyeHeight(eye);
    }
}
