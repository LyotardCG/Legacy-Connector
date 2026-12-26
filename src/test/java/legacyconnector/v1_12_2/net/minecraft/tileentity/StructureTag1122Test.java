package legacyconnector.v1_12_2.net.minecraft.tileentity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A tag read into the view of the game's own structure block reaches that block whole. */
class StructureTag1122Test {
    @BeforeAll static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static final class Placed extends StructureBlockEntity {
        StructureMode mode = StructureMode.LOAD;

        Placed() {
            super(BlockPos.ZERO, Blocks.STRUCTURE_BLOCK.defaultBlockState());
        }

        @Override public boolean hasLevel() { return true; }
        @Override public void setMode(StructureMode value) { mode = value; }
        @Override public StructureMode getMode() { return mode; }
    }

    private static NBTTagCompound tag() {
        var tag = new NBTTagCompound();
        tag.setString("name", "lctest:hut");
        tag.setString("mode", "SAVE");
        tag.setBoolean("powered", true);
        tag.setInteger("sizeX", 48);
        tag.setInteger("posY", -48);
        return tag;
    }

    @Test void theGamesBlockTakesAllOfIt() {
        var block = new Placed();
        new TileEntityStructure(block).readFromNBT(tag());
        assertEquals("lctest:hut", block.getStructureName());
        assertEquals(StructureMode.SAVE, block.mode);
        assertTrue(block.isPowered());
        assertEquals(48, block.getStructureSize().getX());
        assertEquals(-48, block.getStructurePos().getY());
        new TileEntityStructure(block).readFromNBT(new NBTTagCompound());
        assertEquals(StructureMode.DATA, block.mode, "no mode in the tag");
    }

    /** A generator's tile: the game's block has no level yet. */
    @Test void aBlockWithoutALevelTakesTheMode() {
        var block = new StructureBlockEntity(BlockPos.ZERO, Blocks.STRUCTURE_BLOCK.defaultBlockState());
        var state = new net.minecraft.world.level.block.state.BlockState[] {Blocks.STRUCTURE_BLOCK.defaultBlockState()};
        var region = (net.minecraft.world.level.LevelAccessor) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {net.minecraft.world.level.LevelAccessor.class}, (p, m, a) -> switch (m.getName()) {
                    case "getBlockState" -> state[0];
                    case "setBlock" -> { state[0] = (net.minecraft.world.level.block.state.BlockState) a[1]; yield true; }
                    default -> throw new AssertionError("asked for " + m.getName());
                });
        var tile = new TileEntityStructure(block);
        tile.readFromNBT(tag());
        assertEquals(StructureMode.SAVE, block.getMode(), "no world at all");
        tile.world = new Region(region);
        tile.setMode(TileEntityStructure.Mode.CORNER);
        assertEquals(StructureMode.CORNER, block.getMode());
        assertEquals(TileEntityStructure.Mode.CORNER, tile.getMode());
        assertEquals(StructureMode.CORNER, state[0].getValue(net.minecraft.world.level.block.StructureBlock.MODE));
    }

    private static final class Region extends legacyconnector.v1_12_2.net.minecraft.world.World {
        private final net.minecraft.world.level.LevelAccessor region;

        Region(net.minecraft.world.level.LevelAccessor region) {
            super((net.minecraft.world.level.LevelAccessor) null);
            this.region = region;
        }

        @Override public net.minecraft.world.level.LevelAccessor mcc$access() { return region; }
    }

    @Test void aModsOwnTileHasTheOldLimits() {
        var tile = new TileEntityStructure();
        tile.readFromNBT(tag());
        assertEquals(32, tile.getStructureSize().getX());
        assertEquals(-32, tile.getPosition().getY());
        assertEquals("lctest:hut", tile.getName());
    }

    @Test void theAuthorIsTheGamesBlocks() {
        var block = new Placed();
        block.author = "Steve";
        var out = new NBTTagCompound();
        new TileEntityStructure(block).writeToNBT(out);
        assertEquals("Steve", out.getString("author"));
        var in = tag();
        in.setString("author", "Alex");
        new TileEntityStructure(block).readFromNBT(in);
        assertEquals("Alex", block.author);
    }
}
