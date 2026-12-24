package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.16 field id in a string constant of method code takes the field's 1.21.1 name where a later version renamed it for certain (Xaero's minimap
 * compares its model part ids with {@code Field.getName()}); everything else keeps the 1.16.5 name the stages rename by owner.
 */
class Mcp1165ForwardFieldTest {
    private final Mcp1165Names names = names();

    private static Mcp1165Names names() {
        Mcp1165Names n = new Mcp1165Names(Map.of(), Map.of("field_178705_i", "earRight", "field_70170_p", "level", "field_1_a", "shared", "field_2_b", "gone"));
        // stage A1 renames earRight; "shared" is renamed to two names by two owners; "gone" ends at a name 1.21.1 lacks
        n.fieldRenames(List.of(Map.of("earRight", Set.of("rightEar"), "shared", Set.of("x", "y"), "gone", Set.of("stillGone")), Map.of(), Map.of(), Map.of(), Map.of()));
        n.fieldNames1211(Set.of("rightEar", "level", "x", "y"));
        return n;
    }

    @Test
    void renamedFieldTakesItsLaterName() {
        assertEquals("rightEar", names.forwardField("earRight"));
        assertEquals("rightEar", names.forwardConstant("field_178705_i"));
        assertEquals("net.minecraft.client.model.RabbitModel;rightEar", names.forwardConstant("net.minecraft.client.model.RabbitModel;field_178705_i"));
    }

    @Test
    void uncertainRenamesKeepTheOldName() {
        assertEquals("level", names.forwardField("level"), "a 1.21.1 field of that name: some class kept it");
        assertEquals("shared", names.forwardField("shared"), "two owners rename it differently");
        assertEquals("gone", names.forwardField("gone"), "the result is no 1.21.1 field");
        assertEquals("field_70170_p", names.forwardConstant("field_70170_p"), "left to renameString");
    }

    /**
     * Only 1.16 field ids move: a string that is already a name (a native mod's own field, or the 1.16.5 name a later stage renames) stays as it
     * is, even when it equals a renamed Minecraft field's old name, and so does an id the 1.16 table does not know (a mod's own SRG-like name).
     */
    @Test
    void namesThatAreNotIdsStay() {
        assertEquals("earRight", names.forwardConstant("earRight"), "a plain name, though a stage renames a Minecraft field of that name");
        assertEquals("myModField", names.forwardConstant("myModField"));
        assertEquals("com.example.NativeModel;earRight", names.forwardConstant("com.example.NativeModel;earRight"));
        assertEquals("field_999999_zz", names.forwardConstant("field_999999_zz"), "not a 1.16 id the table knows");
    }

    /** With the real stage tables and 1.21.1's members: the rabbit model's ears reach 1.21.1's names; a field 1.21.1 still has stays. */
    @Test
    void realTables() {
        Mcp1165Names real = new Mcp1165Names(Map.of(), Map.of());
        assertEquals("rightEar", real.forwardField("earRight"));
        assertEquals("leftEar", real.forwardField("earLeft"));
        assertEquals("level", real.forwardField("level"));
    }

    /** Through a class: an ldc constant moves on; an annotation value (a mixin selector) keeps the 1.16.5 name the stages rename by owner. */
    @Test
    void onlyMethodConstantsMove() {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "mod/Icons", null, "java/lang/Object", null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new java.util.ArrayList<>(List.of("value", "field_178705_i"));
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "names", "()Ljava/lang/String;", null, null);
        m.visibleAnnotations = new java.util.ArrayList<>(List.of(a));
        m.instructions.add(new LdcInsnNode("field_178705_i"));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        c.methods.add(m);
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        ClassNode out = new ClassNode();
        new ClassReader(names.renameClass(w.toByteArray())).accept(out, 0);
        MethodNode r = out.methods.get(0);
        assertEquals("rightEar", ((LdcInsnNode) r.instructions.getFirst()).cst);
        assertEquals("earRight", r.visibleAnnotations.get(0).values.get(1));
    }
}
