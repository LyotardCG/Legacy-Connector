package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks whose target 1.21.1 renamed or moved to another class (R, C and M rows of mixin-targets.tsv found by the survey), against the real member index. */
class Mixin1201MovedTargetsTest implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String MOB_RENDERER = "net/minecraft/client/renderer/entity/MobRenderer", ENTITY_RENDERER = "net/minecraft/client/renderer/entity/EntityRenderer";
    private static final String CONTEXT = "(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;)V";
    private static final String LISTENER = "net/minecraft/client/multiplayer/ClientPacketListener";

    @Test
    void aListsDrawingIsRenderWidget() {
        ClassNode n = mixin("m/ListMixin", "net/minecraft/client/gui/components/AbstractSelectionList");
        MethodNode h = handler(n, 0, "before", "(Lnet/minecraft/client/gui/GuiGraphics;IIF" + CI + ")V", INJECT, "render");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(selector(h).startsWith("renderWidget"), selector(h));
    }

    @Test
    void leashHooksMoveToTheEntityRenderer() {
        // the mixin extends its target's parent, which is its target now: Mixin refuses that, so the mixin extends Object
        ClassNode n = mixin("m/LeashMixin", MOB_RENDERER);
        n.superName = ENTITY_RENDERER;
        MethodNode init = new MethodNode(ACC_PROTECTED, "<init>", CONTEXT, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, ENTITY_RENDERER, "<init>", CONTEXT, false));
        // and a field of its own, set where the compiler puts initialisers
        n.fields.add(new FieldNode(ACC_PRIVATE, "own", "I", null, null));
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new InsnNode(ICONST_1));
        init.instructions.add(new FieldInsnNode(PUTFIELD, "m/LeashMixin", "own", "I"));
        init.instructions.add(new InsnNode(RETURN));
        n.methods.add(init);
        MethodNode h = handler(n, ACC_STATIC, "sag", "(F)F", MODIFY_VARIABLE, "addVertexPair", "ordinal", 1);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(st.droppedClasses.isEmpty(), String.valueOf(st.dropped));
        assertEquals(List.of(Type.getObjectType(ENTITY_RENDERER)), n.invisibleAnnotations.get(0).values.get(1));
        assertEquals("java/lang/Object", n.superName);
        List<String> ops = new ArrayList<>();
        for (AbstractInsnNode i : init.instructions) ops.add(i instanceof MethodInsnNode mi ? mi.owner + mi.desc : String.valueOf(i.getOpcode()));
        assertEquals(List.of("25", "java/lang/Object()V", "25", "4", "181", "177"), ops);
        assertTrue(selector(h).startsWith("addVertexPair"));
    }

    @Test
    void theClientListenersCleanupIsClose() {
        ClassNode n = mixin("m/ListenerMixin", LISTENER);
        MethodNode end = handler(n, 0, "end", "(" + CI + ")V", INJECT, "cleanup");
        MethodNode light = handler(n, 0, "light", "(IILnet/minecraft/network/protocol/game/ClientboundLightUpdatePacketData;" + CI + ")V", INJECT, "queueLightUpdate");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(selector(end).startsWith("close"), selector(end));
        assertTrue(selector(light).startsWith("applyLightData"), selector(light));
    }

    @Test
    void theWorldNameComesFromItsStorageAccess() {
        String old = "(Ljava/lang/String;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;Lnet/minecraft/server/packs/repository/PackRepository;"
                + "Lnet/minecraft/server/WorldStem;";
        ClassNode n = mixin("m/LoadMixin", "net/minecraft/client/Minecraft");
        handler(n, 0, "loading", old + CI + ")V", INJECT, "doWorldLoad" + old + ")V");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        MethodNode w = n.methods.stream().filter(m -> m.name.equals("loading$mcc1201")).findFirst().orElse(null);
        assertNotNull(w, String.valueOf(st.repair.notes));
        boolean named = false;
        for (AbstractInsnNode i : w.instructions) named |= i instanceof MethodInsnNode mi && mi.name.equals("levelIdOf");
        assertTrue(named);
    }

    private static final String MIGRATE = "org/kylebeep/legacyconnector/v1_20_1/migrate/";

    /** Ad Astra draws its own clouds: with the game's builder of them, and with the view matrix, which the pose stack held. */
    @Test
    void ownCloudsAreBuiltAndTurnedWithTheCamera() {
        String renderer = "net/minecraft/client/renderer/LevelRenderer", pose = "Lcom/mojang/blaze3d/vertex/PoseStack;", matrix = "Lorg/joml/Matrix4f;";
        String build = "(L" + MIGRATE + "CompatBufferBuilder;DDDLnet/minecraft/world/phys/Vec3;)Lcom/mojang/blaze3d/vertex/MeshData;";
        ClassNode n = mixin("m/CloudMixin", renderer);
        MethodNode shadow = new MethodNode(ACC_PROTECTED | ACC_ABSTRACT, "buildClouds", build, null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode h = handler(n, 0, "clouds", "(" + pose + matrix + "FDDD" + CI + ")V", INJECT, "renderClouds(" + pose + matrix + "FDDD)V");
        AbstractInsnNode end = h.instructions.getLast();
        for (AbstractInsnNode i : new AbstractInsnNode[] {new VarInsnNode(ALOAD, 0), new InsnNode(ACONST_NULL), new InsnNode(DCONST_0), new InsnNode(DCONST_0), new InsnNode(DCONST_0),
                new InsnNode(ACONST_NULL), new MethodInsnNode(INVOKEVIRTUAL, n.name, "buildClouds", build, false), new InsnNode(POP)}) h.instructions.insertBefore(end, i);
        h.maxStack = 9;
        h.maxLocals = 11;
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertEquals(List.of("buildClouds(Lcom/mojang/blaze3d/vertex/Tesselator;DDDLnet/minecraft/world/phys/Vec3;)Lcom/mojang/blaze3d/vertex/MeshData;"), callsTo(h, n.name));
        MethodNode wrapper = injector(n);
        assertEquals("renderClouds(" + pose + matrix + matrix + "FDDD)V", selector(wrapper));
        assertEquals(List.of("cameraPose(" + matrix + ")" + pose), callsTo(wrapper, MIGRATE + "MixinTargetClientCompat"));
    }

    /** Draconic Evolution wrote the creative slot packet itself, to send the whole tag: the stream codec does. A hook that calls its mod is still reported. */
    @Test
    void aWholeStackInTheCreativeSlotPacketIsCovered() {
        String packet = "net/minecraft/network/protocol/game/ServerboundSetCreativeModeSlotPacket", buf = "net/minecraft/network/FriendlyByteBuf";
        for (boolean own : new boolean[] {false, true}) {
            ClassNode n = mixin("m/SlotMixin" + own, packet);
            String stack = "Lnet/minecraft/world/item/ItemStack;";
            n.fields.add(shadow(new FieldNode(ACC_PRIVATE, "slotNum", "I", null, null)));
            n.fields.add(shadow(new FieldNode(ACC_PRIVATE, "itemStack", stack, null, null)));
            MethodNode h = handler(n, 0, "write", "(L" + buf + ";" + CI + ")V", INJECT, "write(L" + buf + ";)V");
            AbstractInsnNode end = h.instructions.getLast();
            for (AbstractInsnNode i : new AbstractInsnNode[] {new VarInsnNode(ALOAD, 1), new VarInsnNode(ALOAD, 0), new FieldInsnNode(GETFIELD, n.name, "slotNum", "I"),
                    new MethodInsnNode(INVOKEVIRTUAL, buf, "writeShort", "(I)Lio/netty/buffer/ByteBuf;", false), new InsnNode(POP)}) h.instructions.insertBefore(end, i);
            for (AbstractInsnNode i : new AbstractInsnNode[] {new VarInsnNode(ALOAD, 0), new FieldInsnNode(GETFIELD, n.name, "itemStack", stack), new InsnNode(POP)}) h.instructions.insertBefore(end, i);
            if (own) h.instructions.insertBefore(end, new MethodInsnNode(INVOKESTATIC, "m/Mod", "sent", "()V", false));
            Mixin1201.Stats st = run(n);
            assertEquals(own ? 0 : 1, st.repair.covered, String.valueOf(st.repair.notes));
            assertEquals(own ? 1 : 0, st.repair.dropped, String.valueOf(st.repair.notes));
        }
    }

    private static FieldNode shadow(FieldNode f) {
        f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        return f;
    }

    /** The one method that carries the injector: the handler, or the wrapper that rebuilds its arguments. */
    private static MethodNode injector(ClassNode n) {
        return n.methods.stream().filter(m -> m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> a.desc.equals(INJECT))).findFirst().orElseThrow();
    }

    private static List<String> callsTo(MethodNode m, String owner) {
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c && c.owner.equals(owner)) calls.add(c.name + c.desc);
        return calls;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    private static ClassNode mixin(String name, String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** A handler at HEAD that returns its first argument, or nothing. */
    private static MethodNode handler(ClassNode n, int access, String name, String desc, String injector, String selector, Object... extra) {
        MethodNode m = new MethodNode(ACC_PRIVATE | access, name, desc, null, null);
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.VOID) m.instructions.add(new VarInsnNode(ret.getOpcode(ILOAD), access == ACC_STATIC ? 0 : 1));
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        m.maxLocals = 8;
        m.maxStack = 2;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode(injector);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", injector.equals(INJECT) ? new ArrayList<Object>(List.of(at)) : at));
        a.values.addAll(List.of(extra));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode m) {
        AnnotationNode a = m.visibleAnnotations.get(0);
        return (String) ((List<Object>) a.values.get(a.values.indexOf("method") + 1)).get(0);
    }
}
