package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.junit.jupiter.api.Test;
import testmod1710.PickRenderer1710;

/** A mod's {@code EntityRenderer.getMouseOver}: 1.7.10 took what it wrote into {@code Minecraft.objectMouseOver}. That the player then hits it needs a client. */
class OwnMouseOver1710Test {
    @org.junit.jupiter.api.BeforeAll
    static void boot(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        org.kylebeep.legacyconnector.GameForTests.boot();
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    /** Without a target of its own and without {@code super} the player would have none: the caller searches then. */
    @Test
    void anOverrideThatFindsNothingOutLeavesTheSearchToTheGame() {
        assertFalse(LegacyRendererOverrides.pick(new PickRenderer1710(tick -> { }), 0.5F));
    }

    @Test
    void anOwnTargetIsTheAnswer() {
        assertTrue(LegacyRendererOverrides.pick(new PickRenderer1710(tick -> Minecraft.mcc$set$objectMouseOver(null, new MovingObjectPosition(1, 2, 3, 1, Vec3.createVectorHelper(1.5, 3, 3.5)))), 0));
        assertTrue(LegacyRendererOverrides.pick(new PickRenderer1710(tick -> Minecraft.mcc$set$objectMouseOver(null, null)), 0), "nothing, as the mod said");
        assertFalse(LegacyRendererOverrides.pick(new PickRenderer1710(tick -> { }), 0), "the next frame starts anew");
    }

    @Test
    void theGamesSearchAsSuperIsTheAnswer() {
        assertTrue(LegacyRendererOverrides.pick(new PickRenderer1710(LegacyRendererOverrides::modernPick), 0));
    }

    @Test
    void theTargetInTodaysForm() {
        BlockHitResult hit = (BlockHitResult) LegacyRendererOverrides.modern(new MovingObjectPosition(1, 2, 3, 1, Vec3.createVectorHelper(1.5, 3, 3.5)));
        assertEquals(new BlockPos(1, 2, 3), hit.getBlockPos());
        assertEquals(Direction.UP, hit.getDirection());
        assertEquals(3, hit.getLocation().y);
        assertEquals(HitResult.Type.BLOCK, hit.getType());
        assertEquals(HitResult.Type.MISS, LegacyRendererOverrides.modern(new MovingObjectPosition(1, 2, 3, 1, Vec3.createVectorHelper(0, 0, 0), false)).getType());
        assertNull(LegacyRendererOverrides.modern(null));
    }
}
