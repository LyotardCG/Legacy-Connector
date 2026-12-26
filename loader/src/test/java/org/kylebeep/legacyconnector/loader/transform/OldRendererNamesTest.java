package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.ForwardMembers;
import org.kylebeep.legacyconnector.loader.mapping.NotchNames;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Client members of old versions that are the same member under another name later. */
class OldRendererNamesTest {
    /** The slots a stack is dragged over: 1.5 and 1.6 had another id for the set than 1.7.10. */
    @Test
    void theDraggedOverSlots() {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_5_2, LegacyVersion.V1_6_4}) {
            assertEquals("dragSplittingSlots", ForwardMembers.forVersion(v).field("net/minecraft/client/gui/inventory/GuiContainer", "field_94077_p", null));
        }
    }

    /**
     * ModLoader's {@code EntityRendererProxy} extends the game renderer (1.2.5 {@code lr}, 1.4.7 {@code ban}): a mod's subclass that reads the rain offsets reads
     * the renderer's. (Both versions call them {@code i} and {@code j}; other letters on the 1.2.5 side show that the row was found.)
     */
    @Test
    void theRainOffsetsThroughModLoadersRenderer() throws IOException {
        String table = "C\tc\tlr\tban\nF\tc\tlr\tq\t[F\tban\ti\t[F\nF\tc\tlr\tr\t[F\tban\tj\t[F\n";
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "ModRenderer", null, "EntityRendererProxy", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "run", "()V", null, null);
        mv.visitCode();
        for (String field : new String[] {"q", "r"}) {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitFieldInsn(Opcodes.GETFIELD, "ModRenderer", field, "[F");
            mv.visitInsn(Opcodes.POP);
        }
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("ModRenderer", cw.toByteArray());
        Notch125To147.apply(Notch125To147.parse(new BufferedReader(new StringReader(table)))[0], NotchNames.get("1.4.7"), classes);
        List<String> read = new ArrayList<>();
        new ClassReader(classes.get("ModRenderer")).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitFieldInsn(int op, String owner, String n, String d) {
                        read.add(n);
                    }
                };
            }
        }, 0);
        assertEquals(List.of("i", "j"), read);
    }
}
