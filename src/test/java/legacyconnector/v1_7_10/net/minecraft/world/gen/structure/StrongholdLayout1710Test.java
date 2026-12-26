package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A stronghold laid out by the piece classes themselves, as mods' own stronghold generators do it. The numbers come from the original classes. */
class StrongholdLayout1710Test {
    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static List<StructureComponent> layOut(long seed) {
        Random rand = new Random(seed);
        StructureStrongholdPieces.prepareStructurePieces();
        var start = new StructureStrongholdPieces.Stairs2(0, rand, (int) seed * 16 + 2, -(int) seed * 16 + 2);
        List<StructureComponent> pieces = new ArrayList<>();
        pieces.add(start);
        start.buildComponent(start, pieces, rand);
        while (!start.field_75026_c.isEmpty()) {
            ((StructureComponent) start.field_75026_c.remove(rand.nextInt(start.field_75026_c.size()))).buildComponent(start, pieces, rand);
        }
        return pieces;
    }

    @Test
    void theOriginalsNumberOfPieces() {
        long[] seeds = {0, 1, 2, 3, 4, 399};
        int[] pieces = {98, 71, 23, 163, 229, 144};
        for (int i = 0; i < seeds.length; i++) assertEquals(pieces[i], layOut(seeds[i]).size(), "seed " + seeds[i]);
    }

    /** Generators try again until the start piece knows its portal room: without it they would never end. */
    @Test
    void theStartKnowsThePortalRoomOfTheLayout() {
        for (long seed : new long[] {0, 1, 2, 3, 4, 399}) {
            List<StructureComponent> pieces = layOut(seed);
            var portal = ((StructureStrongholdPieces.Stairs2) pieces.get(0)).strongholdPortalRoom;
            assertNotNull(portal, "seed " + seed);
            assertTrue(pieces.stream().anyMatch(p -> p == portal));
        }
    }

    /** 1.6.4 mods read the open rooms as an ArrayList field. */
    @Test
    void theOpenRoomsAsTheOldField() throws Exception {
        var start = new StructureStrongholdPieces.Stairs2(0, new Random(5), 2, 2);
        Class<?> facade = Class.forName("legacyconnector.v1_6_4.facade.net.minecraft.world.gen.structure.StructureStrongholdPieces$Stairs2");
        ArrayList<Object> mine = new ArrayList<>();
        facade.getMethod("mcc$set$field_75026_c", StructureStrongholdPieces.Stairs2.class, ArrayList.class).invoke(null, start, mine);
        assertSame(mine, start.field_75026_c);
        assertSame(mine, facade.getMethod("mcc$get$field_75026_c", StructureStrongholdPieces.Stairs2.class).invoke(null, start));
    }
}
