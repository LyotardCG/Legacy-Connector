package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * Forge 1.20.1's enum-valued {@code ProjectileImpactEvent} on NeoForge 1.21.1's cancelable one: a legacy handler's
 * {@code setImpactResult(result)} is remembered per event, and {@link #impactResultNullable} reads it back for code that posts the event
 * itself (a mod's copy of the arrow tick) the way Forge's {@code ForgeEventFactory.onProjectileImpactResultNullable} did.
 */
public final class ImpactCompat {
    private static final Map<ProjectileImpactEvent, LegacyImpactResult> RESULTS = Collections.synchronizedMap(new WeakHashMap<>());

    private ImpactCompat() {}

    /** {@code event.setImpactResult(result)}: SKIP_ENTITY on an entity hit is the cancellation NeoForge has; every result is also remembered for {@link #impactResultNullable}. */
    public static void setImpactResult(ProjectileImpactEvent event, LegacyImpactResult result) {
        if (result == null) result = LegacyImpactResult.DEFAULT;
        RESULTS.put(event, result);
        if (result == LegacyImpactResult.SKIP_ENTITY && event.getRayTraceResult().getType() == HitResult.Type.ENTITY) event.setCanceled(true);
    }

    /** {@code event.getImpactResult()}. */
    public static LegacyImpactResult getImpactResult(ProjectileImpactEvent event) {
        LegacyImpactResult result = RESULTS.get(event);
        return result != null ? result : LegacyImpactResult.DEFAULT;
    }

    /**
     * Posts the impact event; null when it was cancelled (Forge's "nullable" answer: a copy of the arrow tick then skips an entity hit
     * and ends the loop for a block hit), otherwise the result a handler set (DEFAULT when none did).
     */
    public static LegacyImpactResult impactResultNullable(Projectile projectile, HitResult hit) {
        ProjectileImpactEvent event = new ProjectileImpactEvent(projectile, hit);
        NeoForge.EVENT_BUS.post(event);
        LegacyImpactResult result = RESULTS.remove(event);
        if (event.isCanceled()) return null;
        return result != null ? result : LegacyImpactResult.DEFAULT;
    }
}
