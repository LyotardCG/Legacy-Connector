package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Spawners the data fixer leaves in their pre-1.18 shape in old structure templates (LegacySpawnerData). */
class LegacySpawnerDataTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static String spawner(String mob) {
        return "{SpawnData:{id:\"" + mob + "\"},SpawnPotentials:[{Entity:{id:\"" + mob + "\"},Weight:3}],Delay:20s,id:\"minecraft:mob_spawner\"}";
    }

    private static CompoundTag template(int version) throws Exception {
        return TagParser.parseTag("{DataVersion:" + version + ",size:[2,1,1],palette:[{Name:\"minecraft:spawner\"},{Name:\"minecraft:grass_path\"}],entities:[],"
                + "blocks:[{pos:[0,0,0],state:0,nbt:" + spawner("minecraft:zombie") + "},{pos:[1,0,0],state:0,nbt:" + spawner("somemod:ghoul") + "}]}");
    }

    @Test
    void aModMobsSpawnerGetsThe118ShapeAVanillaOneIsNotWrappedTwice() throws Exception {
        CompoundTag fixed = DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), template(2586), 2586);
        LegacySpawnerData.completeTemplate(fixed, 2586);
        String expect = "{Delay:20s,SpawnData:{entity:{id:\"%s\"}},SpawnPotentials:[{data:{entity:{id:\"%s\"}},weight:3}],id:\"minecraft:mob_spawner\"}";
        assertEquals(String.format(expect, "minecraft:zombie", "minecraft:zombie"), fixed.getList("blocks", 10).getCompound(0).getCompound("nbt").toString());
        assertEquals(String.format(expect, "somemod:ghoul", "somemod:ghoul"), fixed.getList("blocks", 10).getCompound(1).getCompound("nbt").toString());
        // the rest of the template is the fixer's
        assertEquals("minecraft:dirt_path", fixed.getList("palette", 10).getCompound(1).getString("Name"));
    }

    @Test
    void aTemplateMadeFor118OrLaterIsLeftAlone() throws Exception {
        CompoundTag tag = template(2586);
        CompoundTag before = tag.copy();
        LegacySpawnerData.completeTemplate(tag, LegacySpawnerData.SPAWNER_DATA_VERSION);
        assertEquals(before, tag);
    }

    @Test
    void aSpawnerAlreadyInTheNewShapeOrWithoutDataIsUnchanged() throws Exception {
        CompoundTag current = TagParser.parseTag("{SpawnData:{entity:{id:\"somemod:ghoul\"}},SpawnPotentials:[{data:{entity:{id:\"somemod:ghoul\"}},weight:1}]}");
        assertFalse(LegacySpawnerData.completeSpawner(current));
        assertFalse(LegacySpawnerData.completeSpawner(TagParser.parseTag("{Delay:20s,id:\"minecraft:mob_spawner\"}")));
        // an entry without its Weight counts once, as the fixer read it
        CompoundTag noWeight = TagParser.parseTag("{SpawnPotentials:[{Entity:{id:\"somemod:ghoul\"}}]}");
        LegacySpawnerData.completeSpawner(noWeight);
        assertEquals("{SpawnPotentials:[{data:{entity:{id:\"somemod:ghoul\"}},weight:1}]}", noWeight.toString());
    }

    /** What a 1.14.4 dungeon mod hands to {@code spawner.load}: read in the new shape, its own tag untouched; data in the new shape is passed on as it is. */
    @Test
    void dataAModLoadsIntoASpawner() {
        CompoundTag mob = new CompoundTag();
        mob.putString("id", "minecraft:zombie");
        CompoundTag entry = new CompoundTag();
        entry.put("Entity", mob.copy());
        entry.putInt("Weight", 3);
        ListTag potentials = new ListTag();
        potentials.add(entry);
        CompoundTag spawner = new CompoundTag();
        spawner.put("SpawnData", mob);
        spawner.put("SpawnPotentials", potentials);
        CompoundTag before = spawner.copy();
        CompoundTag read = LegacySpawnerData.present(spawner);
        assertEquals(before, spawner);
        assertEquals("minecraft:zombie", read.getCompound("SpawnData").getCompound("entity").getString("id"));
        CompoundTag first = read.getList("SpawnPotentials", 10).getCompound(0);
        assertEquals(3, first.getInt("weight"));
        assertEquals("minecraft:zombie", first.getCompound("data").getCompound("entity").getString("id"));
        assertSame(read, LegacySpawnerData.present(read));
        CompoundTag delays = new CompoundTag();
        assertSame(delays, LegacySpawnerData.present(delays));
    }
}
