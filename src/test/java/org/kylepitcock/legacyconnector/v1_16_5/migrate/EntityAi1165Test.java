package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Round 10 entity helpers that need no level ({@link EntityAi1165}, {@link Pathing1165}). */
class EntityAi1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void sheepColorsAreTheWoolColoursAsFractions() {
        Map<DyeColor, float[]> colors = EntityAi1165.sheepColors();
        assertEquals(DyeColor.values().length, colors.size());
        int red = Sheep.getColor(DyeColor.RED);
        float[] rgb = colors.get(DyeColor.RED);
        assertEquals((red >> 16 & 255) / 255.0F, rgb[0], 1.0E-6);
        assertEquals((red >> 8 & 255) / 255.0F, rgb[1], 1.0E-6);
        assertEquals((red & 255) / 255.0F, rgb[2], 1.0E-6);
    }

    @Test
    void shotVectorWithoutAngleIsTheDirection() {
        Vector3f straight = EntityAi1165.projectileShotVector(null, new net.minecraft.world.phys.Vec3(3, 0, 4), 0.0F);
        assertEquals(0.6F, straight.x(), 1.0E-5);
        assertEquals(0.0F, straight.y(), 1.0E-5);
        assertEquals(0.8F, straight.z(), 1.0E-5);
        // turned by the crossbow's side angle about the up axis: still level, still unit length
        Vector3f turned = EntityAi1165.projectileShotVector(null, new net.minecraft.world.phys.Vec3(1, 0, 0), 10.0F);
        assertEquals(0.0F, turned.y(), 1.0E-5);
        assertEquals(1.0F, turned.length(), 1.0E-5);
        assertEquals(Math.cos(Math.toRadians(10)), turned.x(), 1.0E-5);
    }

    @Test
    void tridentAndAngles() {
        ItemStack trident = EntityAi1165.tridentStack();
        assertTrue(trident.is(Items.TRIDENT));
        assertEquals(Optional.of(12.5F), Pathing1165.someAngle(12.5F));
    }

    @Test
    void noPoiTypeForProfessionsWithoutAJob() {
        assertNull(org.kylepitcock.legacyconnector.v1_18_2.migrate.PoiTypes1182.none());
    }
}
