package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.*;

import io.netty.buffer.Unpooled;
import java.util.Random;
import java.util.stream.Collectors;
import legacyconnector.v1_12_2.com.mojang.realmsclient.dto.RealmsServer;
import legacyconnector.v1_12_2.com.mojang.realmsclient.dto.RealmsServerList;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.Path;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNodeType;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathPoint;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityStructure;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureVillagePieces;
import legacyconnector.v1_12_2.net.minecraft.world.storage.SaveDataMemoryStorage;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.entity.ModernField1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122;

/** Members of 1.12.2's world, path, tile entity and Realms classes that mods call directly. */
class CommonWorldMembers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void point(PacketBuffer buf, int x, int y, int z) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeFloat(1.5F); // distance from the start
        buf.writeFloat(2.5F); // cost
        buf.writeFloat(3.5F); // cost of the kind of ground
        buf.writeBoolean(true);
        buf.writeInt(PathNodeType.WATER.ordinal());
        buf.writeFloat(4.5F); // distance to the target
    }

    /** A game update that renames one would leave a 1.12.2 animation field at 0 without an error. */
    @Test
    void theGameHasEveryEntityFieldBehindA1122One() throws Exception {
        for (var f : VanillaFields1122.class.getFields()) {
            if (f.get(null) instanceof ModernField1122 field) assertTrue(field.present(), field.toString());
        }
    }

    @Test
    void aStructureBlockSavesHowItIsTurned() {
        TileEntityStructure tile = new TileEntityStructure();
        assertEquals(Mirror.NONE, tile.getMirror());
        assertEquals(Rotation.NONE, tile.getRotation());
        tile.setMirror(Mirror.LEFT_RIGHT);
        TileEntityStructure.mcc$set$rotation(tile, Rotation.CLOCKWISE_90);
        NBTTagCompound saved = tile.writeToNBT(new NBTTagCompound());
        assertEquals("LEFT_RIGHT", saved.getString("mirror"));
        assertEquals("CLOCKWISE_90", saved.getString("rotation"));
        saved.setInteger("posX", -40);
        saved.setInteger("sizeY", 7);
        saved.setString("metadata", "chest");
        saved.setBoolean("ignoreEntities", false);
        saved.setBoolean("showair", true);
        saved.setFloat("integrity", 0.5F);
        saved.setLong("seed", 99L);
        TileEntityStructure read = new TileEntityStructure();
        read.readFromNBT(saved);
        assertEquals(-32, read.getPosition().getX(), "at most 32 blocks away");
        assertEquals(1, read.getPosition().getY());
        NBTTagCompound again = read.writeToNBT(new NBTTagCompound());
        assertEquals(7, again.getInteger("sizeY"));
        assertEquals("chest", again.getString("metadata"));
        assertFalse(again.getBoolean("ignoreEntities"));
        assertTrue(again.getBoolean("showair"));
        assertTrue(again.getBoolean("showboundingbox"));
        assertEquals(0.5F, again.getFloat("integrity"));
        assertEquals(99L, again.getLong("seed"));
        assertEquals(Mirror.LEFT_RIGHT, TileEntityStructure.mcc$get$mirror(read));
        assertEquals(Rotation.CLOCKWISE_90, read.getRotation());
        saved.setString("mirror", "SIDEWAYS");
        read.readFromNBT(saved);
        assertEquals(Mirror.NONE, read.getMirror());
    }

    @Test
    void theLampPostIsAVillagePiece() {
        assertEquals("ViL", legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenStructureIO.getStructureComponentName(new StructureVillagePieces.Torch()));
        var box = StructureVillagePieces.Torch.findPieceBox(null, new java.util.ArrayList<>(), new Random(1), 10, 64, 20, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.SOUTH);
        assertEquals(2, box.maxX - box.minX);
        assertEquals(3, box.maxY - box.minY);
        assertEquals(1, box.maxZ - box.minZ);
    }

    @Test
    void aStorageInMemoryHandsOutNoNumbers() {
        SaveDataMemoryStorage storage = new SaveDataMemoryStorage();
        assertEquals(0, storage.getUniqueDataId("map"));
        assertEquals(0, storage.getUniqueDataId("map"));
    }

    @Test
    void aVillageGetsTheHousesOf1122() {
        var names = StructureVillagePieces.getStructureVillageWeightedPieceList(new Random(4), 1).stream()
                .map(w -> w.villagePieceClass.getSimpleName()).collect(Collectors.toList());
        assertTrue(names.contains("House4Garden"), names.toString());
        assertTrue(names.contains("Field2"), names.toString());
        assertTrue(StructureVillagePieces.getStructureVillageWeightedPieceList(new Random(4), 1).stream().allMatch(w -> w.villagePiecesLimit > 0));
    }

    @Test
    void aRealmIsReadFromTheServicesAnswer() {
        String realm = "{\"id\":5,\"name\":\"Home\",\"motd\":\"Ours\",\"state\":\"OPEN\",\"owner\":\"Alex\",\"ownerUUID\":\"00000000-0000-0001-0000-000000000002\",\"daysLeft\":3,\"expired\":false,"
                + "\"activeSlot\":2,\"worldType\":\"MINIGAME\",\"minigameId\":8,\"minigameName\":\"Spleef\"}";
        RealmsServer read = RealmsServer.parse(realm);
        assertEquals(5L, read.id);
        assertEquals("Home", read.getName());
        assertEquals("Ours", read.getDescription());
        assertEquals("OPEN", read.state.name());
        assertEquals("MINIGAME", read.worldType.name());
        assertEquals("Spleef", read.getMinigameName());
        assertEquals(2, read.activeSlot);
        RealmsServerList list = RealmsServerList.parse("{\"servers\":[" + realm + "]}");
        assertEquals(1, list.servers.size());
        assertEquals(read, list.servers.get(0));
        assertTrue(RealmsServerList.parse("not json").servers.isEmpty());
    }

    @Test
    void aPathIsReadAsTheDebugPacketWroteIt() {
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        buf.writeInt(1);
        point(buf, 9, 64, 9);
        buf.writeInt(2);
        point(buf, 1, 64, 1);
        point(buf, 2, 65, 1);
        buf.writeInt(0);
        buf.writeInt(1);
        point(buf, 3, 64, 3);
        Path path = Path.read(buf);
        assertEquals(0, buf.readableBytes());
        assertEquals(1, path.getCurrentPathIndex());
        assertEquals(2, path.getCurrentPathLength());
        PathPoint second = path.getPathPointFromIndex(1);
        assertEquals(65, second.y);
        assertEquals(1.5F, second.distanceFromOrigin);
        assertEquals(2.5F, second.cost);
        assertEquals(3.5F, second.costMalus);
        assertEquals(4.5F, second.distanceToTarget);
        assertTrue(second.visited);
        assertEquals(PathNodeType.WATER, second.nodeType);
        assertEquals(9, path.getTarget().x);
        assertEquals(0, path.getOpenSet().length);
        assertEquals(3, path.getClosedSet()[0].z);
    }

    private static class Library extends StructureVillagePieces.House1 {
        int first() {
            return chooseProfession(0, 0);
        }
    }

    @Test
    void theLibraryHousesALibrarian() {
        assertEquals(1, new Library().first());
    }

    @Test
    void noBlockOfTheGameBurnsByForgesQuestion() {
        assertFalse(Blocks.LAVA.isBurning(null, null));
        assertFalse(Blocks.FIRE.isBurning(null, null));
    }
}
