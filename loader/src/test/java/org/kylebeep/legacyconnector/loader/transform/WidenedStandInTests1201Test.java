package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@link WidenedStandInTests1201}: the game's own melee goals pass a mod's {@code instanceof MeleeAttackGoal}, although mods' own goals extend a stand-in. */
class WidenedStandInTests1201Test implements Opcodes {
    private static final String GOALS = "net/minecraft/world/entity/ai/goal/", MIG = "org/kylebeep/legacyconnector/v1_20_1/migrate/";

    /** The type a test of {@code type} asks for after the migration, in a class that also casts to it or not. */
    private static String tested(String version, String type, boolean cast) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.name = "test/Patch";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "test", "(Ljava/lang/Object;)Z", null, null);
        if (cast) for (var in : List.of(new VarInsnNode(ALOAD, 0), new TypeInsnNode(CHECKCAST, type), new InsnNode(POP))) m.instructions.add(in);
        TypeInsnNode test = new TypeInsnNode(INSTANCEOF, type);
        for (var in : List.of(new VarInsnNode(ALOAD, 0), test, new InsnNode(IRETURN))) m.instructions.add(in);
        m.maxStack = m.maxLocals = 1;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
        return test.desc;
    }

    @Test
    void aTestOfAStandInAsksForTheGameClassItExtends() {
        for (String version : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"}) {
            assertEquals(GOALS + "MeleeAttackGoal", tested(version, MIG + "LegacyMeleeAttackGoal", false), version);
            assertEquals(GOALS + "ZombieAttackGoal", tested(version, MIG + "LegacyZombieAttackGoal", false), version);
            assertEquals("net/minecraft/client/gui/components/ImageButton", tested(version, MIG + "LegacyImageButton", false), version);
        }
    }

    @Test
    void aClassThatCastsToTheStandInKeepsItsTestAndOtherTypesAreLeftAlone() {
        assertEquals(MIG + "LegacyMeleeAttackGoal", tested("1.20.1", MIG + "LegacyMeleeAttackGoal", true));
        assertEquals(MIG + "LegacySpiderAttackGoal", tested("1.20.1", MIG + "LegacySpiderAttackGoal", false));
        assertEquals(GOALS + "RangedAttackGoal", tested("1.20.1", GOALS + "RangedAttackGoal", false));
    }

    /** A mod zombie's goal extends the stand-in with the 1.20.1 hooks. */
    @Test
    void theZombieGoalIsAStandInWithTheGameClassAboveIt() {
        assertEquals(MIG + "LegacyZombieAttackGoal", Mc1201Tables.forSource("1.18.2").classes.get(GOALS + "ZombieAttackGoal"));
        assertEquals(GOALS + "ZombieAttackGoal", Mc1201Hierarchy.standInSuper(MIG + "LegacyZombieAttackGoal"));
    }

    /** What a class that finds an image button and reads {@code field} of it tests for, casts to and reads from after the migration. */
    private static List<String> buttonReader(String version, String field) {
        String button = MIG + "LegacyImageButton";
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.name = "test/Screen";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "find", "(Ljava/lang/Object;)I", null, null);
        Label none = new Label();
        m.visitVarInsn(ALOAD, 0);
        m.visitTypeInsn(INSTANCEOF, button);
        m.visitJumpInsn(IFEQ, none);
        m.visitVarInsn(ALOAD, 0);
        m.visitTypeInsn(CHECKCAST, button);
        m.visitFieldInsn(GETFIELD, button, field, "I");
        m.visitInsn(IRETURN);
        m.visitLabel(none);
        m.visitFrame(F_SAME, 0, null, 0, null);
        m.visitInsn(ICONST_0);
        m.visitInsn(IRETURN);
        m.visitMaxs(1, 1);
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
        List<String> types = new ArrayList<>();
        for (var in : m.instructions) {
            if (in instanceof TypeInsnNode t) types.add(t.desc);
            else if (in instanceof FieldInsnNode f) types.add(f.owner + "." + f.name);
        }
        return types;
    }

    /** Patchouli finds the recipe book button of the inventory, a plain ImageButton, and reads where it is. */
    @Test
    void aClassThatOnlyUsesWhatTheGameClassHasMovesToIt() {
        String game = "net/minecraft/client/gui/components/ImageButton", button = MIG + "LegacyImageButton";
        for (String version : new String[] {"1.16.5", "1.18.2", "1.19.2"}) {
            assertEquals(List.of(game, game, game + ".x"), buttonReader(version, "x"), version);
            assertEquals(List.of(button, button, button + ".xTexStart"), buttonReader(version, "xTexStart"), version);
        }
    }

    @Test
    void theListOfTheButtonsOwnMembersIsComplete() throws Exception {
        String source = Files.readString(Path.of("../src/main/java/" + MIG + "LegacyImageButton.java"));
        var own = WidenedStandInTests1201.OWN_MEMBERS.get(MIG + "LegacyImageButton");
        var fields = Pattern.compile("(?m)^    (?:protected|public) (?:final )?\\w+ (\\w+);").matcher(source);
        int found = 0;
        for (; fields.find(); found++) assertTrue(own.contains(fields.group(1)), fields.group(1));
        assertEquals(6, found);
        for (String name : own) assertTrue(source.contains(name), name);
    }
}
