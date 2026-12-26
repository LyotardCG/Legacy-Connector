package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureBoundingBox;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureComponent;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What a 1.7.10 village component sees of a modern village: a ring built around the paths (Witchery's town wall widens each by 20 blocks across it
 * and 7 along it) covers every building and stands no further out than around 1.7.10's houses.
 */
class VillageStandIns1710Test {
    private static final int ACROSS = 20;

    @BeforeAll
    static void game() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** The stand-ins of a street along x (z 0 to 2) with one building of this depth behind it or in front of it. */
    @SuppressWarnings("unchecked")
    private static List<StructureComponent> standIns(int depth, boolean behind) throws Exception {
        BoundingBox street = new BoundingBox(0, 64, 0, 30, 66, 2);
        BoundingBox house = behind ? new BoundingBox(5, 64, 3, 13, 70, 2 + depth) : new BoundingBox(5, 64, -depth, 13, 70, -1);
        var element = new LegacyVillagePoolElement("none", "plains", List.of(street), List.of(house), StructureTemplatePool.Projection.RIGID);
        var start = new StructureVillagePieces.Start(null, 0, new Random(0), 0, 0, new ArrayList<>(), 0);
        var m = LegacyVillagePoolElement.class.getDeclaredMethod("standIns", StructureVillagePieces.Start.class, int.class);
        m.setAccessible(true);
        return (List<StructureComponent>) m.invoke(element, start, 0);
    }

    private static void check(int depth, boolean behind, int strips) throws Exception {
        String what = depth + " deep, " + (behind ? "behind" : "in front");
        List<StructureComponent> all = standIns(depth, behind);
        List<StructureComponent> paths = all.stream().filter(c -> c instanceof StructureVillagePieces.Path).toList();
        assertEquals(strips + 1, paths.size(), what + ": strips and the street");
        assertEquals(strips + 2, all.size(), what + ": and the building itself");
        StructureBoundingBox house = all.get(0).getBoundingBox();
        assertEquals(depth, house.maxZ - house.minZ + 1, what + ": the whole building is occupied ground");
        StructureBoundingBox atStreet = paths.get(strips - 1).getBoundingBox();
        assertEquals(behind ? 3 : -1, atStreet.minZ, what + ": the strip at the street comes last");
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (StructureComponent p : paths) {
            low = Math.min(low, p.getBoundingBox().minZ - ACROSS);
            high = Math.max(high, p.getBoundingBox().maxZ + ACROSS);
        }
        assertTrue(low <= house.minZ && high >= house.maxZ, what + ": the ring covers the building");
        assertTrue(low >= -23 && high <= 2 + 23, what + ": the ring stands at most 23 blocks from the street, not " + low + " to " + high);
    }

    @Test
    void theRingStandsAsFarOutAsAroundOldHouses() throws Exception {
        for (boolean behind : new boolean[] {true, false}) {
            check(7, behind, 1);
            check(13, behind, 1);
            check(15, behind, 3);
        }
    }

    /** A mod's building beside the end of the street: the ring, seven blocks along each path, goes around it as well. */
    @Test
    void theRingGoesAroundTheOtherAddedBuildings() throws Exception {
        BoundingBox street = new BoundingBox(0, 64, 0, 30, 66, 2);
        BoundingBox house = new BoundingBox(5, 64, 3, 13, 70, 9), keep = new BoundingBox(23, 64, 3, 38, 89, 18), post = new BoundingBox(2, 64, -2, 3, 65, -1);
        var m = Class.forName("org.kylebeep.legacyconnector.core.worldgen.VillageAdditions").getDeclaredMethod("neighbours", List.class, List.class, BoundingBox.class);
        m.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<BoundingBox> known = (List<BoundingBox>) m.invoke(null, List.of(house), List.of(post, keep), post);
        assertEquals(List.of(house, keep), known, "the wall's post knows the buildings added after it, not itself");
        var element = new LegacyVillagePoolElement("none", "plains", List.of(street), known, StructureTemplatePool.Projection.RIGID);
        var standIns = LegacyVillagePoolElement.class.getDeclaredMethod("standIns", StructureVillagePieces.Start.class, int.class);
        standIns.setAccessible(true);
        int high = Integer.MIN_VALUE;
        for (Object c : (List<?>) standIns.invoke(element, new StructureVillagePieces.Start(null, 0, new Random(0), 0, 0, new ArrayList<>(), 0), 0)) {
            if (c instanceof StructureVillagePieces.Path p) high = Math.max(high, p.getBoundingBox().maxX + 7);
        }
        assertTrue(high > keep.maxX(), "the ring ends at " + high + ", inside the keep that ends at " + keep.maxX());
    }

    /** A piece saved before the lowest row moved onto the ground keeps the answer it was begun with; a new one says where it stands. */
    @Test
    void aPieceSavedByAnOlderVersionKeepsItsHeight() {
        var ops = net.minecraft.nbt.NbtOps.INSTANCE;
        var element = new LegacyVillagePoolElement("none", "plains", List.of(), List.of(), StructureTemplatePool.Projection.RIGID);
        var saved = (net.minecraft.nbt.CompoundTag) LegacyVillagePoolElement.CODEC.codec().encodeStart(ops, element).getOrThrow();
        assertEquals(71, LegacyVillagePoolElement.CODEC.codec().parse(ops, saved).getOrThrow().average(71));
        saved.remove("on_ground");
        assertEquals(72, LegacyVillagePoolElement.CODEC.codec().parse(ops, saved).getOrThrow().average(71));
    }

    /** The same paths, for the land under a wall that follows them. */
    @Test
    void thePathsForTheLandAreThoseOfTheList() throws Exception {
        BoundingBox street = new BoundingBox(0, 64, 0, 30, 66, 2), house = new BoundingBox(5, 64, 3, 13, 70, 22);
        var paths = new LegacyVillagePoolElement("none", "plains", List.of(street), List.of(house), StructureTemplatePool.Projection.RIGID).paths();
        List<String> listed = new ArrayList<>();
        for (StructureComponent c : standIns(20, true)) {
            StructureBoundingBox b = c.getBoundingBox();
            if (c instanceof StructureVillagePieces.Path) listed.add(new BoundingBox(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ).toString());
        }
        assertEquals(listed, paths.stream().map(BoundingBox::toString).toList());
        // 20 blocks across from there are 8 behind the building, as behind 1.7.10's deepest house at the street
        assertEquals(22 + 8 - ACROSS, paths.stream().mapToInt(BoundingBox::maxZ).max().orElseThrow());
    }
}
