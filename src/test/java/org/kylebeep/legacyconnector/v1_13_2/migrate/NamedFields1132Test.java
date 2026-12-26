package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Every static field row of forward/1.13.2 whose value a helper makes from the field's SRG id: the helper knows the id. */
class NamedFields1132Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void everyRowsIdIsKnown() throws Exception {
        int rows = 0;
        for (String line : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.13.2/mc-fields.tsv"))) {
            String[] f = line.split("\t");
            if (line.startsWith("#") || f.length < 6 || !f[4].equals("none-name")) continue;
            int dot = f[5].lastIndexOf('.');
            Object value = Class.forName(f[5].substring(0, dot).replace('/', '.')).getMethod(f[5].substring(dot + 1), String.class).invoke(null, f[1]);
            assertNotNull(value, f[1]);
            rows++;
        }
        assertTrue(rows > 100, "rows: " + rows);
    }

    @Test
    void someValues() {
        assertEquals("COUNT_RANGE", Biomes1132.decoratorName("field_201923_r"));
        assertEquals(Blocks.SAND.defaultBlockState(), Biomes1132.state("field_203956_U"));
        assertEquals(33984, Glx1132.number("field_77478_a"));
        assertTrue(Glx1132.flag("field_148824_g"));
        assertFalse(Glx1132.flag("field_153214_y"));
        assertEquals("minecraft:entities/enderman", Loot1132.table("field_186439_u").toString());
    }
}
