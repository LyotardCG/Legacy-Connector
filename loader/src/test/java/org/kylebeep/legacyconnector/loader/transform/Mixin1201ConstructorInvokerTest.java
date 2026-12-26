package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** An enum mixin's constructor {@code @Invoker}: dropped with the mixin when 1.21.1 reshaped the constructor, kept when it exists. */
class Mixin1201ConstructorInvokerTest implements Opcodes {
    private static final String ICON = "net/minecraft/client/GuiMessageTag$Icon";

    private static ClassNode mixinWithCtorInvoker(String desc) {
        ClassNode n = new ClassNode();
        n.name = "mod/mixin/IconMixin";
        n.superName = "java/lang/Object";
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.methods = new ArrayList<>();
        MethodNode m = new MethodNode(ACC_STATIC, "create", desc, null, null);
        AnnotationNode inv = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        inv.values = new ArrayList<>(List.of("value", "<init>"));
        m.visibleAnnotations = new ArrayList<>(List.of(inv));
        n.methods.add(m);
        return n;
    }

    @Test
    void reshapedEnumConstructorIsReported() {
        assertNotNull(McMembers1201.get(ICON), "the 1.21.1 member index must know the chat icon enum");
        // 1.20.1: name, ordinal, texture u/v/width/height; 1.21.1 takes a sprite instead
        ClassNode n = mixinWithCtorInvoker("(Ljava/lang/String;IIIII)L" + ICON + ";");
        assertEquals("<init>(Ljava/lang/String;IIIII)V", Mixin1201.missingConstructorInvoker(n, List.of(ICON)));
    }

    @Test
    void chatIconInvokerIsRedeclaredForTheSpriteConstructor() throws Exception {
        String oldDesc = "(Ljava/lang/String;IIIII)L" + ICON + ";";
        ClassNode n = mixinWithCtorInvoker(oldDesc);
        // static { create("CHAT_X", 7, 0, 16, 9, 9); }
        MethodNode clinit = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        clinit.visitLdcInsn("CHAT_X");
        clinit.visitIntInsn(BIPUSH, 7);
        clinit.visitInsn(ICONST_0);
        clinit.visitIntInsn(BIPUSH, 16);
        clinit.visitIntInsn(BIPUSH, 9);
        clinit.visitIntInsn(BIPUSH, 9);
        clinit.visitMethodInsn(INVOKESTATIC, n.name, "create", oldDesc, false);
        clinit.visitInsn(POP);
        clinit.visitInsn(RETURN);
        clinit.maxStack = 6;
        clinit.maxLocals = 0;
        n.methods.add(clinit);
        assertEquals(1, ChatIconEnumMixin1201.apply(n, List.of(ICON)));
        String newDesc = "(Ljava/lang/String;ILnet/minecraft/resources/ResourceLocation;II)L" + ICON + ";";
        assertEquals(newDesc, n.methods.get(0).desc);
        assertNull(Mixin1201.missingConstructorInvoker(n, List.of(ICON)), "the re-declared invoker names a 1.21.1 constructor");
        org.objectweb.asm.tree.MethodInsnNode call = null;
        for (var in : clinit.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.name.equals("create")) call = mi;
        assertEquals(newDesc, call.desc);
        new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(n.name, clinit);
    }

    /** 1.21.1's poses have a network id that must be the next free one: zero, as before, was the id of another pose, and the enum did not load. */
    @Test
    void aNewNetworkIdIsTheOrdinal() {
        String pose = "net/minecraft/world/entity/Pose";
        MethodNode m = mixinWithCtorInvoker("(Ljava/lang/String;I)L" + pose + ";").methods.get(0);
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.enumConstructorInvokerRewritten(m, m.visibleAnnotations.get(0), pose));
        List<Integer> read = new ArrayList<>();
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.VarInsnNode v) read.add(v.var);
        assertEquals(List.of(0, 1, 1, 1), read, "the name asked for with the ordinal, the ordinal, the id");
    }

    /** An appender of poses (static hook that calls {@code create(name, last.ordinal() + n)}) keeps its mixin; one whose new constructor wants a texture does not. */
    @Test
    void aFactoryWhoseValuesAreAllKnownKeepsItsMixin() throws Exception {
        String pose = "net/minecraft/world/entity/Pose";
        ClassNode n = mixinWithCtorInvoker("(Ljava/lang/String;I)L" + pose + ";");
        assertEquals("<init>(Ljava/lang/String;I)V", Mixin1201.missingConstructorInvoker(n, List.of(pose)), "1.21.1's takes the network id too");
        assertEquals(List.of("create(Ljava/lang/String;I)L" + pose + ";"), Mixin1201.knownEnumConstructors(n, List.of(pose)));
        assertNull(Mixin1201.missingConstructorInvoker(n, List.of(pose)));
        MethodNode create = n.methods.get(0);
        assertEquals("(Ljava/lang/String;I)L" + pose + ";", create.desc, "the mod's calls stay");
        create.maxLocals = 2;
        create.maxStack = 5;
        new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(n.name, create);

        ClassNode icon = mixinWithCtorInvoker("(Ljava/lang/String;IIIII)L" + ICON + ";");
        assertEquals(List.of(), Mixin1201.knownEnumConstructors(icon, List.of(ICON)));
        assertEquals("<init>(Ljava/lang/String;IIIII)V", Mixin1201.missingConstructorInvoker(icon, List.of(ICON)));
    }

    @Test
    void existingConstructorIsKept() {
        String present = McMembers1201.get(ICON).methods().stream().filter(k -> k.startsWith("<init>(")).findFirst().orElseThrow();
        String args = present.substring("<init>".length(), present.indexOf(')') + 1);
        assertNull(Mixin1201.missingConstructorInvoker(mixinWithCtorInvoker(args + "L" + ICON + ";"), List.of(ICON)));
    }

    /** The id table is made right after {@code $VALUES}: a constant a hook at the end or the mixin's own initializer adds is not in it. */
    @Test
    void aConstantAddedAfterTheIdTableIsNamed() {
        String pose = "net/minecraft/world/entity/Pose", factory = "create(Ljava/lang/String;I)L" + pose + ";";
        for (Object[] c : new Object[][] {{"TAIL", true}, {"FIELD", false}}) {
            ClassNode n = mixinWithCtorInvoker("(Ljava/lang/String;I)L" + pose + ";");
            MethodNode add = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "add", "()V", null, null), hook = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "hook", "()V", null, null);
            add.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC, n.name, "create", "(Ljava/lang/String;I)L" + pose + ";", false));
            hook.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC, n.name, "add", "()V", false));
            AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;"), inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
            at.values = new ArrayList<>(List.of("value", c[0]));
            inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("<clinit>")), "at", new ArrayList<>(List.of(at))));
            hook.visibleAnnotations = new ArrayList<>(List.of(inject));
            n.methods.add(add);
            n.methods.add(hook);
            assertEquals(c[1], Mixin1201.lateEnumConstants(n, pose, factory));
        }
    }

    @Test
    void aLateConstantAddedThroughALambdaIsNamedToo() {
        String pose = "net/minecraft/world/entity/Pose", desc = "(Ljava/lang/String;I)L" + pose + ";";
        ClassNode n = mixinWithCtorInvoker(desc);
        MethodNode hook = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "hook", "()V", null, null);
        hook.instructions.add(new org.objectweb.asm.tree.InvokeDynamicInsnNode("apply", "()Ljava/util/function/BiFunction;",
                new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "()V", false),
                new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, n.name, "create", desc, false)));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;"), inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        at.values = new ArrayList<>(List.of("value", "TAIL"));
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("<clinit>")), "at", new ArrayList<>(List.of(at))));
        hook.visibleAnnotations = new ArrayList<>(List.of(inject));
        n.methods.add(hook);
        assertEquals(true, Mixin1201.lateEnumConstants(n, pose, "create" + desc));
    }
}
