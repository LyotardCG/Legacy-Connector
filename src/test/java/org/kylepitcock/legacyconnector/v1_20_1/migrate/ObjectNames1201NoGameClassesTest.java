package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;

/**
 * {@link ObjectNames1201} takes every {@code Object.toString()}, {@code String.valueOf(Object)} and string concatenation of legacy code, mixin config
 * plugins included, which run before the mixin configs are prepared: a game class it resolved there was loaded too early (the whole ATM7 pack stopped
 * with {@code SignalGetterHookMixin} "loaded too early" when these lived in {@code RoundCompat}, whose static state holds game classes). Its constant
 * pool names no Minecraft or NeoForge game class.
 */
class ObjectNames1201NoGameClassesTest {
    @Test
    void namesNoGameClass() throws Exception {
        byte[] bytes;
        try (InputStream in = ObjectNames1201.class.getResourceAsStream("ObjectNames1201.class")) {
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
