package org.kylepitcock.legacyconnector.v1_16_5.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.resources.model.BakedModel;

/**
 * Forge 36-40's {@code ForgeHooksClient.handleCameraTransforms}: the model's {@code handlePerspective} got a fresh pose stack, and when it pushed a
 * pose there ({@code TransformationMatrix.push}, as {@code PerspectiveMapWrapper} and IE's OBJ items do) that pose was multiplied into the caller's.
 * 1.21.1 hands {@code applyTransform} the item renderer's own stack and expects the transform applied in place, so a legacy model left its pose
 * pushed ("Pose stack not empty"). A model whose class still has the legacy {@code handlePerspective} (the layer bridges {@code applyTransform} to it)
 * runs under Forge's protocol again; every other model as before.
 */
public final class PerspectiveStack1165 {
    private PerspectiveStack1165() {}

    private static final Map<Class<?>, Boolean> LEGACY = new ConcurrentHashMap<>();

    /** {@code model.applyTransform(context, pose, leftHand)}, {@code apply} running it on the given stack. */
    public static BakedModel apply(BakedModel model, PoseStack pose, Function<PoseStack, BakedModel> apply) {
        if (model == null || !LEGACY.computeIfAbsent(model.getClass(), PerspectiveStack1165::legacy)) return apply.apply(pose);
        PoseStack fresh = new PoseStack();
        BakedModel result = apply.apply(fresh);
        if (!fresh.clear()) {
            pose.last().pose().mul(fresh.last().pose());
            pose.last().normal().mul(fresh.last().normal());
        }
        return result;
    }

    /** The class or a superclass declares Forge 36-40's {@code handlePerspective(context, pose)}. */
    static boolean legacy(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                for (var m : c.getDeclaredMethods()) {
                    if (m.getName().equals("handlePerspective") && m.getParameterCount() == 2
                            && m.getParameterTypes()[0] == net.minecraft.world.item.ItemDisplayContext.class && m.getParameterTypes()[1] == PoseStack.class) {
                        return true;
                    }
                }
            } catch (LinkageError e) {
                return false;
            }
        }
        return false;
    }
}
