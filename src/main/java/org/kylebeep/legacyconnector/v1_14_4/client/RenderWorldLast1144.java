package org.kylebeep.legacyconnector.v1_14_4.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.LevelRenderer;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.client.WorldLastCount;
import org.kylebeep.legacyconnector.client.WorldLastDepth;
import org.kylebeep.legacyconnector.v1_14_4.migrate.WorldGl1144;
import org.kylebeep.legacyconnector.v1_20_1.ZombieAid1201;

/**
 * Forge 28's {@code RenderWorldLastEvent}. It had no pose: the camera's rotation was in the GL model-view, where handlers drew with
 * {@code GlStateManager}. When 1.21.1's last stage comes the model-view is empty, so what they drew stood still in front of north, whatever way the player
 * looked. The event is posted with the rotation in the model-view. From 1.15 on the event has a pose ({@code RenderLevelLast1182}) and the model-view was empty.
 * <p>1.13.2 and 1.14.4 drew the translucent blocks with {@code depthMask(false)}, so handlers drew against the depth without them
 * ({@link WorldLastDepth}); 1.15's translucent render type writes depth, as today's does.
 */
public class RenderWorldLast1144 extends Event {
    private final LevelRenderer context;
    private final float partialTicks;

    public RenderWorldLast1144(LevelRenderer context, float partialTicks) {
        this.context = context;
        this.partialTicks = partialTicks;
    }

    public LevelRenderer getContext() {
        return context;
    }

    public float getPartialTicks() {
        return partialTicks;
    }

    /** Called at the end of the level ({@code AFTER_LEVEL}). */
    public static void post(RenderLevelStageEvent e, float partialTicks) {
        if (!heard()) return;
        WorldLastDepth.draw(() -> atEnd(e.getModelViewMatrix(), () -> WorldLastCount.during(
                () -> NeoForge.EVENT_BUS.post(new RenderWorldLast1144(e.getLevelRenderer(), partialTicks)))));
    }

    /** Whether a mod listens to the event (without one nothing is posted and no depth is copied). */
    public static boolean heard() {
        return ZombieAid1201.Listeners.any(NeoForge.EVENT_BUS, RenderWorldLast1144.class);
    }

    /** Runs {@code draw} with {@code rotation} as the model-view and the depth test on, as 1.14 had it at the end of the world. */
    public static void atEnd(Matrix4f rotation, Runnable draw) {
        turned(rotation, () -> WorldGl1144.run(draw));
    }

    /** Runs {@code draw} with {@code rotation} as the model-view. */
    public static void turned(Matrix4f rotation, Runnable draw) {
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(rotation);
        RenderSystem.applyModelViewMatrix();
        try {
            draw.run();
        } finally {
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }
}
