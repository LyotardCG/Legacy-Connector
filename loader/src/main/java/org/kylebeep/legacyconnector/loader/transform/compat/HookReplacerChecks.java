package org.kylebeep.legacyconnector.loader.transform.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The hook replacer that ASJCore bundles (com.KAIIIAK.classManipulators) checks, after each class it patches, whether every replacement so far found its
 * place, and throws when one marked mandatory did not. On 1.7.10 that stopped the game. Here the Minecraft classes are only scanned, some replacements
 * find nothing in them, and the exception would then take the hooks of every later class of any mod with it. The check does nothing instead; the library
 * has already logged each replacement that was not applied.
 */
public final class HookReplacerChecks {
    static final String MANAGER = "com/KAIIIAK/classManipulators/HoldersManager";
    private static final String CHECK = "mandatoriesCheck";

    private HookReplacerChecks() {}

    /** The class with the check emptied; every other class as it is. */
    public static byte[] lenient(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        if (!reader.getClassName().equals(MANAGER)) return bytes;
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor out = super.visitMethod(access, name, desc, signature, exceptions);
                if (!name.equals(CHECK) || !desc.equals("()V") || (access & Opcodes.ACC_STATIC) == 0) return out;
                out.visitCode();
                out.visitInsn(Opcodes.RETURN);
                out.visitMaxs(0, 0);
                out.visitEnd();
                return null;
            }
        }, 0);
        return writer.toByteArray();
    }
}
