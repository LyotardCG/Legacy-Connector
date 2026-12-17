package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;

/**
 * {@link Early1201} runs in mixin config plugins, before every mixin config is prepared: a game class it resolves (an {@code instanceof Holder}, a
 * {@code FluidStack.class}) is loaded there, and every mixin targeting it then fails with "loaded too early" (KubeJS's HolderMixin did). Its constant pool
 * names no Minecraft or NeoForge game class.
 */
class Early1201NoGameClassesTest {
    @Test
    void namesNoGameClass() throws Exception {
        byte[] bytes;
        try (InputStream in = Early1201.class.getResourceAsStream("Early1201.class")) {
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
