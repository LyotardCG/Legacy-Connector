package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;

/** {@link EarlyCalls1201} runs in mixin config plugins: a game class it resolves is loaded before the mixins into it, and the game ends. */
class EarlyCalls1201NoGameClassesTest {
    @Test
    void namesNoGameClass() throws Exception {
        byte[] bytes;
        try (InputStream in = EarlyCalls1201.class.getResourceAsStream("EarlyCalls1201.class")) {
            bytes = in.readAllBytes();
        }
        ClassReader r = new ClassReader(bytes);
        char[] buf = new char[r.getMaxStringLength()];
        List<String> game = new ArrayList<>();
        for (int i = 1; i < r.getItemCount(); i++) {
            int at = r.getItem(i);
            if (at == 0 || bytes[at - 1] != 7) continue; // CONSTANT_Class
            String name = r.readUTF8(at, buf);
            if (name.startsWith("net/minecraft/") || name.startsWith("net/neoforged/neoforge/")) game.add(name);
        }
        assertEquals(List.of(), game);
    }
}
