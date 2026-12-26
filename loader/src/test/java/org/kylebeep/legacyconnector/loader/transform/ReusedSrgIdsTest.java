package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.ForwardMembers;
import org.kylebeep.legacyconnector.loader.mapping.ForwardRenames;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;

/** SRG ids a later version gave to another member: a mod's use keeps the meaning the id had in the mod's version, not the 1.12.2 name of the id. */
class ReusedSrgIdsTest {
    private static final String WORLD_POS = "Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;";
    private static final String STATE = "Lnet/minecraft/block/state/IBlockState;";
    private static final String BOX = "Lnet/minecraft/util/AxisAlignedBB;";

    private static LegacyRemapper remapper(LegacyVersion version) {
        LegacyRemapper r = new LegacyRemapper(LegacyVersion.V1_12_2, McpMappings.forVersion(version), new ShimIndex(Map.of()), null);
        r.sourceRenames(ForwardRenames.forVersion(version));
        r.sourceMembers(ForwardMembers.forVersion(version));
        r.notchLocals(Map.of(
                "mod/Mount", new String[] {"net/minecraft/entity/passive/EntityAnimal"},
                "mod/Pipe", new String[] {"net/minecraft/block/Block"}));
        return r;
    }

    @Test
    void theForwardMovementIsNotTheVerticalOne() {
        for (LegacyVersion version : List.of(LegacyVersion.V1_8_9, LegacyVersion.V1_9_4, LegacyVersion.V1_10_2, LegacyVersion.V1_11_2)) {
            LegacyRemapper r = remapper(version);
            // a mount reads its rider's movement keys: with 1.12.2's name of the id it read the vertical movement, always 0
            assertEquals("moveForward", r.mapFieldName("net/minecraft/entity/EntityLivingBase", "field_70701_bs", "F"));
            assertEquals("moveForward", r.mapFieldName("net/minecraft/entity/player/EntityPlayer", "field_70701_bs", "F"));
            assertEquals("moveForward", r.mapFieldName("mod/Mount", "field_70701_bs", "F"));
            assertEquals("moveStrafing", r.mapFieldName("mod/Mount", "field_70702_br", "F"));
            assertEquals("setMoveForward", r.mapMethodName("mod/Mount", "func_70657_f", "(F)V"));
        }
    }

    @Test
    void theBoxesOf18AreNotSwapped() {
        LegacyRemapper r = remapper(LegacyVersion.V1_8_9);
        for (String owner : new String[] {"net/minecraft/block/Block", "mod/Pipe"}) {
            assertEquals("getCollisionBoundingBox", r.mapMethodName(owner, "func_180640_a", "(" + WORLD_POS + STATE + ")" + BOX));
            assertEquals("getSelectedBoundingBox", r.mapMethodName(owner, "func_180646_a", "(" + WORLD_POS + ")" + BOX));
        }
        // from 1.9 on the ids mean what they mean in 1.12.2
        LegacyRemapper later = remapper(LegacyVersion.V1_9_4);
        String tail = "Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/AxisAlignedBB;";
        assertEquals("getSelectedBoundingBox", later.mapMethodName("mod/Pipe", "func_180640_a", "(" + STATE + "Lnet/minecraft/world/World;" + tail));
        assertEquals("getCollisionBoundingBox", later.mapMethodName("mod/Pipe", "func_180646_a", "(" + STATE + "Lnet/minecraft/world/World;" + tail));
    }

    /** Reflection names an id in a string, without an owner. */
    @Test
    void anIdInAStringKeepsItsMeaning() {
        for (LegacyVersion version : List.of(LegacyVersion.V1_8_9, LegacyVersion.V1_9_4, LegacyVersion.V1_10_2, LegacyVersion.V1_11_2)) {
            LegacyRemapper r = remapper(version);
            assertEquals("moveForward", r.mapString("field_70701_bs"));
            assertEquals("setMoveForward", r.mapString("func_70657_f"));
            assertEquals("moveStrafing", r.mapString("field_70702_br"));
        }
        assertEquals("getCollisionBoundingBox", remapper(LegacyVersion.V1_8_9).mapString("func_180640_a"));
        assertEquals("getPlayerList", remapper(LegacyVersion.V1_8_9).mapString("func_71203_ab"));
        assertEquals("getSelectedBoundingBox", remapper(LegacyVersion.V1_9_4).mapString("func_180640_a"));
    }
}
