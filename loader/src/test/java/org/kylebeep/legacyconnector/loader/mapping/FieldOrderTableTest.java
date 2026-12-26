package org.kylebeep.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FieldOrderTableTest {
    @TempDir
    Path dir;

    @Test
    void fieldsKeepTheMappingsOrderUnderTheFinalNames() throws Exception {
        String members = "    int first -> a\n    java.util.Map second -> b\n    1:2:void third() -> c\n";
        Files.writeString(dir.resolve("old.txt"), "# comment\nnet.minecraft.Old -> x:\n" + members + "other.Lib -> y:\n" + members);
        Files.writeString(dir.resolve("new.txt"), "net.minecraft.New -> x:\n" + members);
        Files.createDirectories(dir.resolve("f/2"));
        Files.writeString(dir.resolve("f/2/mc-classes.tsv"), "net/minecraft/Old\tnet/minecraft/New\n");
        Files.writeString(dir.resolve("f/2/mc-fields.tsv"), "net/minecraft/New\tfirst\tI\tprimary\t-\t-\n");
        FieldOrderTable.main(new String[] {dir.resolve("out.tsv").toString(), dir.resolve("f").toString(), "1=" + dir.resolve("old.txt"), "2=" + dir.resolve("new.txt")});
        assertEquals(List.of("1,2\tnet/minecraft/New\tprimary second"), Files.readAllLines(dir.resolve("out.tsv")));
    }
}
