package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.fabric.compat.FabricAsmEnums;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** Plain code and mixins that Sinytra Connector, Forgified Fabric API or a dedicated server would end the start over. */
class ConnectorCodeTest {
    private static final String PLAYER = "net/minecraft/world/entity/player/Player", WRAP = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";

    private static ClassNode type(String name) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        return n;
    }

    private static byte[] bytes(ClassNode n) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        return w.toByteArray();
    }

    private static ClassNode node(byte[] b) {
        ClassNode n = new ClassNode();
        new ClassReader(b).accept(n, 0);
        return n;
    }

    private static MethodNode method(ClassNode n, String name) {
        return n.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElse(null);
    }

    public static final class Loaded extends ClassLoader {
        Class<?> define(byte[] b) {
            return defineClass(null, b, 0, b.length);
        }
    }

    @Test
    void aTextThatLooksLikeAFieldNameIsReadTheSame() throws Exception {
        for (String text : new String[] {"field_", "comp_sync", "field_name:Ljava/util/Map;"}) {
            ClassNode n = type("my/mod/Text");
            var m = n.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "text", "()Ljava/lang/String;", null, null);
            m.visitLdcInsn(text);
            m.visitInsn(Opcodes.ARETURN);
            m.visitMaxs(1, 0);
            byte[] fit = ConnectorCode.fit(bytes(n));
            for (var in : node(fit).methods.get(0).instructions) if (in instanceof LdcInsnNode l) assertEquals(" " + text, l.cst);
            assertEquals(text, new Loaded().define(fit).getMethod("text").invoke(null));
        }
        for (String text : new String[] {"field_1234", "myfield_", "comp_ sync"}) {
            ClassNode n = type("my/mod/Text");
            var m = n.visitMethod(Opcodes.ACC_STATIC, "text", "()Ljava/lang/String;", null, null);
            m.visitLdcInsn(text);
            m.visitInsn(Opcodes.ARETURN);
            m.visitMaxs(1, 0);
            byte[] b = bytes(n);
            assertSame(b, ConnectorCode.fit(b), text);
        }
    }

    @Test
    void theIdRemapEventIsTheLayers() {
        ClassNode n = type("my/mod/Events");
        var m = n.visitMethod(Opcodes.ACC_STATIC, "listen", "(Lnet/minecraft/core/Registry;)V", null, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "net/fabricmc/fabric/api/event/registry/RegistryIdRemapCallback", "event",
                "(Lnet/minecraft/core/Registry;)Lnet/fabricmc/fabric/api/event/Event;", true);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 1);
        MethodInsnNode call = (MethodInsnNode) node(ConnectorCode.fit(bytes(n))).methods.get(0).instructions.get(1);
        assertEquals("org/kylebeep/legacyconnector/fabric/v1_20_1/FabricRegistryEvents.idRemap", call.owner + "." + call.name);
        assertFalse(call.itf);
    }

    @Test
    void theEnumLibraryAsksTheLayerFirst() throws Exception {
        ClassNode n = type("com/chocohead/mm/EnumExtender");
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "lambda$0", "(Lcom/chocohead/mm/api/EnumAdder;Lorg/objectweb/asm/tree/ClassNode;)V", null, null);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 2);
        n.methods.add(m);
        ClassNode out = node(FabricAsmEnums.fit("com/chocohead/mm/EnumExtender.class", bytes(n)));
        assertTrue(java.util.stream.StreamSupport.stream(out.methods.get(0).instructions.spliterator(), false)
                .anyMatch(in -> in instanceof MethodInsnNode c && c.owner.endsWith("/EnumExtensions") && c.name.equals("fit")));
        new Analyzer<>(new BasicVerifier()).analyze(out.name, out.methods.get(0));
        byte[] other = bytes(type("my/mod/EnumExtender"));
        assertSame(other, FabricAsmEnums.fit("my/mod/EnumExtender.class", other));
    }

    private static ClassNode mixin(String target, String injector, String method, String at) {
        ClassNode n = type("my/mod/mixin/M");
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "handler", "()V", null, null);
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(at == null ? List.of("value", "RETURN", "ordinal", 1) : List.of("value", "INVOKE", "target", at));
        AnnotationNode a = new AnnotationNode(injector);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(method)), "at", new ArrayList<>(List.of(point))));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.visitInsn(Opcodes.RETURN);
        h.visitMaxs(0, 1);
        n.methods.add(h);
        return n;
    }

    private static Path game(Path file, String asks) throws Exception {
        ClassNode n = type(PLAYER);
        var m = n.visitMethod(Opcodes.ACC_PUBLIC, "hurtCurrentlyUsedShield", "(F)V", null, null);
        var start = new org.objectweb.asm.Label();
        var end = new org.objectweb.asm.Label();
        m.visitLabel(start);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/item/ItemStack", asks, "(Lnet/minecraft/world/item/Item;)Z", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitLabel(end);
        m.visitLocalVariable("this", "L" + PLAYER + ";", null, start, end, 0);
        m.visitLocalVariable("damage", "F", null, start, end, 1);
        m.visitMaxs(2, 2);
        return Files.write(file, FabricTranslator.zip(Map.of(PLAYER + ".class", bytes(n))));
    }

    @Test
    void whatConnectorSendsToAClassOfTheOldForgeIsTakenOut(@TempDir Path temp) throws Exception {
        String is = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z";
        try (GameCode game = new GameCode(game(temp.resolve("clean.jar"), "is"), game(temp.resolve("patched.jar"), "canPerformAction"))) {
            List<String> notes = new ArrayList<>();
            MethodNode h = method(node(ConnectorMixins.fit(bytes(mixin(PLAYER, WRAP, "hurtCurrentlyUsedShield(F)V", is)), Set.of(), game, notes)), "handler");
            assertTrue(h.visibleAnnotations == null || h.visibleAnnotations.isEmpty());
            assertEquals(1, notes.size());
        }
    }

    @Test
    void anInjectorIntoAMethodTheClassDoesNotHaveIsNotRequired(@TempDir Path temp) throws Exception {
        try (GameCode game = new GameCode(game(temp.resolve("clean.jar"), "is"), game(temp.resolve("patched.jar"), "is"))) {
            for (String method : new String[] {"getPickupItem()V", "hurtCurrentlyUsedShield(F)V"}) {
                ClassNode n = mixin(PLAYER, INJECT, method, null);
                n.methods.get(0).visibleAnnotations.get(0).values.addAll(List.of("locals",
                        new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILSOFT"}));
                List<Object> values = method(node(ConnectorMixins.fit(bytes(n), Set.of(), game, new ArrayList<>())), "handler").visibleAnnotations.get(0).values;
                assertEquals(method.startsWith("get"), values.contains("require"), method);
            }
        }
    }

    @Test
    void aVariableOrConstantThatIsNowhereTakesTheInjectorOff(@TempDir Path temp) throws Exception {
        try (GameCode game = new GameCode(game(temp.resolve("clean.jar"), "is"), game(temp.resolve("patched.jar"), "is"))) {
            // hurtCurrentlyUsedShield(float) has a float to change and no int
            for (String desc : new String[] {"(I)I", "(F)F"}) {
                ClassNode n = mixin(PLAYER, "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", "hurtCurrentlyUsedShield", null);
                MethodNode h = n.methods.get(0);
                h.desc = desc;
                h.instructions.clear();
                h.visitVarInsn(desc.startsWith("(I") ? Opcodes.ILOAD : Opcodes.FLOAD, 1);
                h.visitInsn(desc.startsWith("(I") ? Opcodes.IRETURN : Opcodes.FRETURN);
                h.visitMaxs(1, 2);
                ((AnnotationNode) ((List<?>) h.visibleAnnotations.get(0).values.get(3)).get(0)).values = new ArrayList<>(List.of("value", "HEAD"));
                List<String> notes = new ArrayList<>();
                MethodNode out = method(node(ConnectorMixins.fit(bytes(n), Set.of(), game, notes)), "handler");
                assertEquals(desc.startsWith("(I"), out.visibleAnnotations == null || out.visibleAnnotations.isEmpty(), desc + notes);
            }
            ClassNode n = mixin(PLAYER, "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;", "lambda$gone$0()V", null);
            ((AnnotationNode) ((List<?>) n.methods.get(0).visibleAnnotations.get(0).values.get(3)).get(0)).values =
                    new ArrayList<>(List.of("value", "CONSTANT", "args", new ArrayList<>(List.of("floatValue=0.12"))));
            MethodNode out = method(node(ConnectorMixins.fit(bytes(n), Set.of(), game, new ArrayList<>())), "handler");
            assertTrue(out.visibleAnnotations == null || out.visibleAnnotations.isEmpty());
        }
    }

    private static void callsClient(ClassNode n, String name, List<AnnotationNode> annotations) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, "()V", null, null);
        m.visibleAnnotations = annotations;
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/client/Minecraft", "getInstance", "()Lnet/minecraft/client/Minecraft;", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 1);
        n.methods.add(m);
    }

    @Test
    void aMixinNamesNoClientClassOnAServer() {
        ClassNode n = mixin(PLAYER, INJECT, "tick()V", null);
        callsClient(n, "injected", new ArrayList<>(List.of(n.methods.get(0).visibleAnnotations.get(0))));
        callsClient(n, "own", null);
        callsClient(n, "replaced", new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;"))));
        List<String> notes = new ArrayList<>();
        ClassNode out = node(ConnectorMixins.withoutClientCode(bytes(n), notes));
        assertEquals(2, notes.size());
        assertEquals(1, method(out, "handler").visibleAnnotations.size(), "the other injections stay");
        assertNull(method(out, "replaced"));
        for (String name : new String[] {"injected", "own"}) {
            MethodNode m = method(out, name);
            assertTrue(m.visibleAnnotations == null || m.visibleAnnotations.isEmpty());
            assertTrue(java.util.stream.StreamSupport.stream(m.instructions.spliterator(), false)
                    .noneMatch(in -> in instanceof MethodInsnNode c && c.owner.startsWith("net/minecraft/client/")));
        }
        ClassNode client = mixin("net/minecraft/client/Minecraft", INJECT, "tick()V", null);
        callsClient(client, "own", null);
        byte[] b = bytes(client);
        assertArrayEquals(b, ConnectorMixins.withoutClientCode(b, notes), "never applied on a server");
    }
}
