package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/**
 * A mod built in MCP's net.minecraft.src and moved to the default package by its release obfuscator keeps the MCP package in its
 * generic signatures: those names are the mod's own classes, not layer API to synthesize.
 */
class BetaMcpPackageSignatureTest implements Opcodes {
    @Test void staleMcpPackageInSignaturesNamesTheModsOwnClass() {
        var node = new ClassWriter(0);
        node.visit(V1_8, ACC_PUBLIC, "McpNode", null, "java/lang/Object", null);
        node.visitEnd();
        var path = new ClassWriter(0);
        path.visit(V1_8, ACC_PUBLIC, "McpPath", null, "java/lang/Object", null);
        path.visitField(ACC_PUBLIC, "open", "Ljava/util/List;", "Ljava/util/List<Lnet/minecraft/src/McpNode;>;", null).visitEnd();
        // a name in net/minecraft/src/ that is no class of the set stays as it is (layer API or synthesized)
        path.visitField(ACC_PUBLIC, "other", "Ljava/util/List;", "Ljava/util/List<Lnet/minecraft/src/NotInThisJar;>;", null).visitEnd();
        // the ModLoader API keeps its shim name
        path.visitField(ACC_PUBLIC, "mods", "Ljava/util/List;", "Ljava/util/List<Lnet/minecraft/src/BaseMod;>;", null).visitEnd();
        path.visitEnd();
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("McpNode", node.toByteArray());
        classes.put("McpPath", path.toByteArray());
        BetaDeobfuscator.apply(new LegacyJar(Path.of("mcp-package-signatures.jar")), classes);
        String movedNode = classes.keySet().stream().filter(n -> n.endsWith("/McpNode")).findFirst().orElseThrow();
        String movedPath = classes.keySet().stream().filter(n -> n.endsWith("/McpPath")).findFirst().orElseThrow();
        var read = new ClassNode();
        new ClassReader(classes.get(movedPath)).accept(read, 0);
        Map<String, String> signatures = new HashMap<>();
        for (var f : read.fields) signatures.put(f.name, f.signature);
        assertEquals("Ljava/util/List<L" + movedNode + ";>;", signatures.get("open"));
        assertEquals("Ljava/util/List<Lnet/minecraft/src/NotInThisJar;>;", signatures.get("other"));
        assertTrue(signatures.get("mods").contains("net/minecraft/src/BaseMod"), signatures.get("mods"));
    }
}
