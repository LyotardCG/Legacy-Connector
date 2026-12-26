package org.kylebeep.legacyconnector.loader.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class DroppedLibraryItems1201Test {
    private static String data(String path, String text) {
        byte[] out = DroppedLibraryItems1201.scan(List.of(), Map.of(path, text.getBytes(StandardCharsets.UTF_8)));
        return out == null ? null : new String(out, StandardCharsets.UTF_8);
    }

    private static String code(String... constants) {
        ClassNode c = new ClassNode();
        c.name = "a/B";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "f", "()V", null, null);
        for (String s : constants) m.visitLdcInsn(s);
        c.methods.add(m);
        byte[] out = DroppedLibraryItems1201.scan(List.of(c), Map.of());
        return out == null ? null : new String(out, StandardCharsets.UTF_8);
    }

    @Test
    void recipesLootTagsAndAModsOwnDataNameTheItem() {
        assertEquals("irons_spellbooks:arcane_salvage\n", data("data/a/recipe/bead.json", "{\"key\":{\"B\":{\"item\":\"irons_spellbooks:arcane_salvage\"}}}"));
        assertEquals("irons_spellbooks:arcane_debris\n", data("data/a/loot_table/x.json", "{\"name\":\"irons_spellbooks:arcane_debris\"}"));
        assertEquals("irons_spellbooks:arcane_debris\n", data("data/splendid_slimes/slimes/ink.json", "{\"foods\":[{\"item\":\"irons_spellbooks:arcane_debris\"}]}"));
        assertEquals("irons_spellbooks:arcane_debris\nirons_spellbooks:arcane_salvage\n",
                data("data/a/tags/item/x.json", "{\"values\":[\"irons_spellbooks:arcane_salvage\",{\"id\":\"irons_spellbooks:arcane_debris\",\"required\":false}]}"));
    }

    @Test
    void otherItemsAndFilesOutsideTheDataDoNot() {
        assertNull(data("data/a/recipe/x.json", "{\"item\":\"irons_spellbooks:arcane_ingot\"}"));
        assertNull(data("data/a/recipe/x.json", "{\"item\":\"irons_spellbooks:arcane_salvage_block\"}"));
        assertNull(data("data/a/recipe/x.json", "{\"item\":\"other:arcane_salvage\",\"fluid\":\"a:molten_arcane_salvage\"}"));
        assertNull(data("assets/a/lang/en_us.json", "{\"x\":\"irons_spellbooks:arcane_salvage\"}"));
    }

    @Test
    void codeNamesItInOneTextOrInTwo() {
        assertEquals("irons_spellbooks:arcane_debris\n", code("irons_spellbooks:arcane_debris"));
        assertEquals("irons_spellbooks:arcane_salvage\n", code("arcane_salvage", "irons_spellbooks"));
        assertNull(code("arcane_salvage"));
        assertNull(code("irons_spellbooks", "arcane_ingot"));
    }
}
