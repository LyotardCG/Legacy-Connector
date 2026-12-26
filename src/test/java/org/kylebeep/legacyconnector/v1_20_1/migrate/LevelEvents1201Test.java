package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The numbers of level events between a mod up to 1.20.1 and 1.21.1 (both read from the versions' {@code LevelRenderer.levelEvent}). */
class LevelEvents1201Test {
    @Test
    void aRecordStopsAsInTheModsVersion() {
        assertEquals(1010, LevelEvents1201.gameType(1010, true, 1), "a disc plays");
        assertEquals(1010, LevelEvents1201.gameType(1010, true, 0));
        assertEquals(1011, LevelEvents1201.gameType(1010, false, 1), "up to 1.19.2 no disc stopped the record");
        assertEquals(1010, LevelEvents1201.gameType(1010, false, 0), "1.20.1 ignored an item that is no disc");
        assertEquals(1011, LevelEvents1201.gameType(1011, true, 0), "1.20.1 stopped a record with 1011");
    }

    @Test
    void theClosingIronDoorOfOlderModsIsNoStoppedRecord() {
        int moved = LevelEvents1201.gameType(1011, true, 1);
        assertEquals(LevelEvents1201.MOVED + 1011, moved);
        assertEquals(1011, LevelEvents1201.modType(moved, 1), "a mod's override sees its own number");
        assertEquals(1010, LevelEvents1201.modType(1011, 1), "the game stops a record: 1010 with no item up to 1.19.2");
        assertEquals(0, LevelEvents1201.modData(null, 1011, 7, 1));
        assertEquals(1011, LevelEvents1201.modType(1011, 0));
    }

    @Test
    void everyOtherNumberComesBackAsItWas() {
        for (int type = 1000; type < 3100; type++) {
            for (int era = 0; era < 4; era++) {
                assertEquals(type, LevelEvents1201.modType(LevelEvents1201.gameType(type, true, era), era), "event " + type);
                if (type != 1010 && type != 2006 && !(type == 1009 && era >= 2)) assertEquals(5, LevelEvents1201.gameData(null, type, 5, era));
            }
        }
    }

    @Test
    void aSongWithoutADiscSurvivesAWrappingLevel() {
        assertEquals(3, LevelEvents1201.gameData(null, 1010, -4, 0), "modData hands song 3 on as -(3 + 1)");
        assertEquals(-4, LevelEvents1201.modData(null, 1010, -4, 0));
    }

    @Test
    void particlesAsTheOldGameCountedThem() {
        GameForTests.boot();
        assertEquals(1 + 45, particles(Blocks.STONE, 0), "0 is 15, three times that over a solid block");
        assertEquals(1 + 30, particles(Blocks.WATER, 10));
        assertEquals(1 + 10, particles(Blocks.OAK_FENCE, 10), "takes no bone meal: 1.21.1 shows none");
        assertEquals(0, particles(Blocks.AIR, 10));
    }

    /** 1.15.2's body: no wide form, no first particle at the block's middle. */
    @Test
    void theOldestParticlesStayInsideTheBlock() {
        GameForTests.boot();
        old = true;
        try {
            assertEquals(15, particles(Blocks.STONE, 0));
            assertEquals(10, particles(Blocks.WATER, 10));
            assertEquals(0, particles(Blocks.AIR, 10));
        } finally {
            old = false;
        }
        assertEquals(LevelEvents1201.MOVED + 2005, LevelEvents1201.gameType(2005, true, 3));
        assertEquals(2005, LevelEvents1201.gameType(2005, true, 2));
    }

    /** 1.20.1's client did nothing for the doors' numbers; the older ones' come back as sounds. */
    @Test
    void doorsSoundForTheVersionsThatHadThem() {
        for (int door : new int[] {1005, 1006, 1007, 1008, 1012, 1013, 1014, 1036, 1037}) {
            assertEquals(door, LevelEvents1201.gameType(door, true, 0));
            assertEquals(LevelEvents1201.MOVED + door, LevelEvents1201.gameType(door, true, 1));
            LevelEvents1201.play(null, door, null, 0); // silent: a sound would ask the level
        }
        assertEquals(LevelEvents1201.MOVED + 1011, LevelEvents1201.modType(LevelEvents1201.MOVED + 1011, 0), "an older mod's door is no stopped record to a 1.20.1 mod");
    }

    @Test
    void theOldFireballAlwaysSounds() {
        assertEquals(1, LevelEvents1201.gameData(null, 2006, 0, 3), "1.15.2's own sent 0 and was heard");
        assertEquals(0, LevelEvents1201.gameData(null, 2006, 0, 2));
        assertEquals(0, LevelEvents1201.modData(null, 2006, 1, 3));
        assertEquals(-1, LevelEvents1201.gameData(null, 2006, LevelEvents1201.modData(null, 2006, -1, 3), 3), "a silent one of 1.21.1 stays silent");
    }

    /** Up to 1.16.5 the client never read the data of 1009; since 1.17.1 only 0 is that sound. */
    @Test
    void aFireIsPutOutWhateverTheData() {
        for (int era = 2; era < 4; era++) for (int data : new int[] {-1, 0, 1, 7}) assertEquals(0, LevelEvents1201.gameData(null, 1009, data, era));
        assertEquals(-1, LevelEvents1201.gameData(null, 1009, -1, 1));
        assertEquals(1, LevelEvents1201.gameData(null, 1009, LevelEvents1201.modData(null, 1009, 1, 2), 2), "the game's own is handed on as it was");
    }

    private static boolean old;

    private static int particles(Block block, int count) {
        int[] seen = new int[1];
        RandomSource random = RandomSource.create(1);
        LevelAccessor level = (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (p, m, a) -> switch (m.getName()) {
            case "getBlockState" -> block.defaultBlockState();
            case "getRandom" -> random;
            case "addParticle" -> {
                seen[0]++;
                yield null;
            }
            default -> throw new UnsupportedOperationException(m.toString());
        });
        if (old) LevelEvents1201.addGrowthParticles1152(level, new BlockPos(3, 64, 5), count);
        else LevelEvents1201.addGrowthParticles(level, new BlockPos(3, 64, 5), count);
        return seen[0];
    }
}
