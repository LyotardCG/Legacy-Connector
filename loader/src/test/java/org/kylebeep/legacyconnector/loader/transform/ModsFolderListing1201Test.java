package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.20.1 mod listing a folder goes through the helper that adds the jars of {@code mods/1.20.1/} when the folder is the mods folder. */
class ModsFolderListing1201Test implements Opcodes {
    private static final String TAIL = "legacyconnector/v1_20_1/Early1201"; // the mods-folder helpers run in mixin config plugins

    private static MethodInsnNode rewrite(int opcode, String owner, String name, String desc, String methodDesc, int loads) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Finder";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "list", methodDesc, null, null);
        for (int i = 0; i < loads; i++) m.instructions.add(new VarInsnNode(ALOAD, i));
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        assertEquals(1, ForgeApiRewrites1201.apply(n));
        return (MethodInsnNode) m.instructions.getLast().getPrevious();
    }

    @Test
    void fileListingsGoToTheHelper() {
        MethodInsnNode a = rewrite(INVOKEVIRTUAL, "java/io/File", "listFiles", "()[Ljava/io/File;", "(Ljava/io/File;)[Ljava/io/File;", 1);
        assertEquals(TAIL + ".fileListFiles(Ljava/io/File;)[Ljava/io/File;", a.owner + "." + a.name + a.desc);
        assertEquals(INVOKESTATIC, a.getOpcode());

        MethodInsnNode b = rewrite(INVOKEVIRTUAL, "java/io/File", "listFiles", "(Ljava/io/FileFilter;)[Ljava/io/File;",
                "(Ljava/io/File;Ljava/io/FileFilter;)[Ljava/io/File;", 2);
        assertEquals(TAIL + ".fileListFiles(Ljava/io/File;Ljava/io/FileFilter;)[Ljava/io/File;", b.owner + "." + b.name + b.desc);

        MethodInsnNode c = rewrite(INVOKEVIRTUAL, "java/io/File", "listFiles", "(Ljava/io/FilenameFilter;)[Ljava/io/File;",
                "(Ljava/io/File;Ljava/io/FilenameFilter;)[Ljava/io/File;", 2);
        assertEquals(TAIL + ".fileListFiles(Ljava/io/File;Ljava/io/FilenameFilter;)[Ljava/io/File;", c.owner + "." + c.name + c.desc);

        MethodInsnNode d = rewrite(INVOKESTATIC, "java/nio/file/Files", "list", "(Ljava/nio/file/Path;)Ljava/util/stream/Stream;",
                "(Ljava/nio/file/Path;)Ljava/util/stream/Stream;", 1);
        assertEquals(TAIL + ".filesList(Ljava/nio/file/Path;)Ljava/util/stream/Stream;", d.owner + "." + d.name + d.desc);
    }
}
