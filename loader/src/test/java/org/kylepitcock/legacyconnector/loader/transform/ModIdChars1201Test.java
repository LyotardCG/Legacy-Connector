package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/** Forge 1.16 mod ids with - or . load under a valid FML id and keep the original as their namespace. */
class ModIdChars1201Test {
    @Test
    void idsAreMadeValid() {
        assertEquals("projectred_core", ModIdChars1201.fmlId("projectred-core"));
        assertEquals("cb_multipart", ModIdChars1201.fmlId("cb_multipart"));
        assertEquals("a_b_c", ModIdChars1201.fmlId("A.b-c"));
    }

    @Test
    void tomlKeepsTheNamespace() {
        String toml = "modLoader=\"javafml\"\n[[mods]]\nmodId=\"projectred-core\"\nversion=\"1\"\n[[dependencies.projectred-core]]\n    modId=\"forge\"\n"
                + "[[dependencies.projectred-core]]\n    modId=\"cb-lib\"\n";
        String out = ModIdChars1201.rewriteToml(toml);
        assertEquals("modLoader=\"javafml\"\n[[mods]]\nmodId=\"projectred_core\"\nversion=\"1\"\n"
                + "namespace=\"projectred-core\" # the mod's own id, kept as its namespace by Legacy Connector\n"
                + "[[dependencies.projectred_core]]\n    modId=\"forge\"\n[[dependencies.projectred_core]]\n    modId=\"cb_lib\"\n", out);
        String valid = "[[mods]]\nmodId=\"fine_id\"\n";
        assertEquals(valid, ModIdChars1201.rewriteToml(valid));
        assertTrue(ModIdChars1201.rewriteToml("[[mods]]\nmodId=\"a-b\"").endsWith("namespace=\"a-b\" # the mod's own id, kept as its namespace by Legacy Connector\n"));
    }

    @Test
    void annotationsFollow() {
        ClassNode n = new ClassNode();
        n.name = "x/Main";
        AnnotationNode mod = new AnnotationNode("Lnet/neoforged/fml/common/Mod;");
        mod.visit("value", "projectred-core");
        AnnotationNode sub = new AnnotationNode("Lnet/neoforged/fml/common/EventBusSubscriber;");
        sub.visit("modid", "projectred-core");
        n.visibleAnnotations = new java.util.ArrayList<>(List.of(mod, sub));
        assertEquals(2, ModIdChars1201.apply(List.of(n)));
        assertEquals("projectred_core", mod.values.get(1));
        assertEquals("projectred_core", sub.values.get(1));
    }

    /** A sub-table of a dependency entry ([dependencies.owner.mc-publish]) keeps its path: only the first key is the mod id. */
    @org.junit.jupiter.api.Test
    void dependencySubTablesKeepTheirPath() {
        String toml = "modLoader=\"javafml\"\n[[mods]]\nmodId=\"gtceu\"\n[[dependencies.gtceu]]\nmodId=\"ldlib\"\n[dependencies.gtceu.mc-publish]\nignore=false\n"
                + "[[dependencies.gtceu]]\nmodId=\"configuration\"\n[dependencies.gtceu.mc-publish]\nignore=false\n";
        org.junit.jupiter.api.Assertions.assertEquals(toml, ModIdChars1201.rewriteToml(toml));
        org.junit.jupiter.api.Assertions.assertEquals("cb_lib.mc-publish", ModIdChars1201.headerKey("cb-lib.mc-publish"));
        org.junit.jupiter.api.Assertions.assertEquals("my_mod", ModIdChars1201.headerKey("\"my.mod\""));
    }
}
