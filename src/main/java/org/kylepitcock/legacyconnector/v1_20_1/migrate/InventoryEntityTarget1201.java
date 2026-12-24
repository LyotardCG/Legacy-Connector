package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.LivingEntity;

/**
 * The arguments of 1.16-1.19's {@code InventoryScreen.renderEntityInInventory(x, y, scale, mouseX, mouseY, entity)}, rebuilt from 1.21.1's
 * {@code renderEntityInInventoryFollowsMouse(graphics, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, entity)} for a mixin of the old method
 * ({@code mixin-targets.tsv}). The old method drew the entity with its feet at {@code (x, y)}, turned by {@code atan(mouseX / 40)} and
 * {@code atan(mouseY / 40)} (the mouse relative to the entity); the new one draws it inside the box {@code x1..x2, y1..y2}, centred, and turns it by the
 * same arctangents of the box centre minus the mouse.
 */
public final class InventoryEntityTarget1201 {
    private InventoryEntityTarget1201() {}

    /** The old x: the entity's horizontal centre, the middle of the box (as 1.21.1 computes it, as an int). */
    public static int centre(int x1, int x2) {
        return (int) ((x1 + x2) / 2.0F);
    }

    /**
     * The old y: where 1.21.1 puts the entity's feet. It translates to the box centre, scales by {@code scale / entityScale} and moves by
     * {@code bbHeight / 2 + yOffset * entityScale} (feet at the model's origin, up drawn upwards).
     */
    public static int feet(int y1, int y2, int scale, float yOffset, LivingEntity entity) {
        float centre = (y1 + y2) / 2.0F;
        if (entity == null) return Math.round(centre);
        float entityScale = entity.getScale();
        if (entityScale == 0.0F) return Math.round(centre);
        return Math.round(centre + scale / entityScale * (entity.getBbHeight() / 2.0F + yOffset * entityScale));
    }

    /** The old mouseX / mouseY: the box centre minus the mouse, the value whose arctangent over 40 turns the entity in both versions. */
    public static float towards(int a1, int a2, float mouse) {
        return (a1 + a2) / 2.0F - mouse;
    }
}
