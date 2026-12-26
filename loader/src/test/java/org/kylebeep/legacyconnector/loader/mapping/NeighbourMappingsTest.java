package org.kylebeep.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Members of the neighbour release are joined by SRG id; what the supported release lacks keeps its id. */
class NeighbourMappingsTest {
    @Test
    void joinsByIdAndKeepsTheIdOfWhatIsGone() throws IOException {
        String srg = """
                PK: . net/minecraft/src
                CL: aa net/minecraft/src/Thing
                CL: ab net/minecraft/src/Gone
                CL: net/minecraft/client/Minecraft net/minecraft/client/Minecraft
                FD: aa/a net/minecraft/src/Thing/field_1_a
                FD: aa/b net/minecraft/src/Thing/field_2_b
                FD: net/minecraft/client/Minecraft/g net/minecraft/client/Minecraft/field_3_g
                MD: aa/a (Laa;)V net/minecraft/src/Thing/func_1_a (Lnet/minecraft/src/Thing;)V
                MD: ab/q ()V net/minecraft/src/Gone/func_1_a ()V
                MD: aa/c ()V net/minecraft/src/Thing/func_2_c ()V
                """;
        String base = """
                C zz net/minecraft/thing/Thing java/lang/Object -
                C net/minecraft/client/Minecraft net/minecraft/client/Minecraft java/lang/Object -
                F zz k field_1_a
                F net/minecraft/client/Minecraft h field_3_g
                M zz m (Lzz;)V func_1_a
                M zz x ()V func_2_c
                M net/minecraft/client/Minecraft y ()V func_2_c
                """;
        int[] counts = new int[4];
        List<String> rows = NeighbourMappings.join(reader(srg), reader(base), counts);
        assertEquals(List.of("C\taa\tzz", "C\tab\tnet/minecraft/src/Gone", "C\tnet/minecraft/client/Minecraft\tnet/minecraft/client/Minecraft",
                "F\taa\ta\tk", "F\taa\tb\tfield_2_b", "F\tnet/minecraft/client/Minecraft\tg\th",
                "M\taa\ta\t(Laa;)V\tm", "M\taa\tc\t()V\tx", "M\tab\tq\t()V\tm"), rows);
        assertArrayEquals(new int[] {2, 3, 5, 6}, counts);
    }

    private static BufferedReader reader(String text) {
        return new BufferedReader(new StringReader(text));
    }
}
