package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityEnderCrystal;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.AbstractSkeleton;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityStray;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMooshroom;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.client.DrawOnly1122;
import org.kylebeep.legacyconnector.v1_7_10.client.DrawOnly1710;

/** Vanilla entities a mod makes without a world, only to draw them: which game entity draws them, and where. */
class DrawOnlyEntitiesTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final class ModFrame extends EntityItemFrame {
        ModFrame() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }

    @Test
    void a1710EntityHasTheTypeOfItsExactClass() {
        assertEquals(EntityType.ITEM_FRAME, DrawOnly1710.typeOf(new EntityItemFrame((legacyconnector.v1_7_10.net.minecraft.world.World) null)));
        assertEquals(EntityType.CHEST_MINECART, DrawOnly1710.typeOf(new EntityMinecartChest(null)));
        assertNull(DrawOnly1710.typeOf(new ModFrame()), "a mod's own class is not a vanilla entity");
    }

    @Test
    void a1710FrameIsDrawnInTheMiddleOfTheBlockBeforeItsWall() {
        var offset = DrawOnly1710.offset(new EntityItemFrame((legacyconnector.v1_7_10.net.minecraft.world.World) null));
        // nothing set: the wall is block 0 0 0, the frame faces south
        assertEquals(0.5D, offset.x, 1.0E-6);
        assertEquals(0.5D, offset.y, 1.0E-6);
        assertEquals(1.5D - 0.46875D, offset.z, 1.0E-6);
    }

    @Test
    void a1122PortDrawsOnlyWhatLooksLikeIt() {
        assertTrue(DrawOnly1122.betterThanPort(EntityEnderCrystal.class, null));
        assertTrue(DrawOnly1122.betterThanPort(EntityMooshroom.class, EntityCow.class));
        assertTrue(DrawOnly1122.betterThanPort(EntityStray.class, AbstractSkeleton.class));
        assertFalse(DrawOnly1122.betterThanPort(EntitySkeleton.class, AbstractSkeleton.class));
        assertFalse(DrawOnly1122.betterThanPort(EntityZombie.class, EntityZombie.class));
        assertFalse(DrawOnly1122.betterThanPort(String.class, null), "not a vanilla entity: the white box stays, as in 1.12.2");
    }
}
