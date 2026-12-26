package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * {@code ChunkMap.TrackedEntity.seenBy} holds players for mods up to 1.16.5 and connections since 1.17, under one erased type: a 1.16 mixin's player in the
 * game's set stopped the server at the next broadcast.
 */
class TrackedPlayers1165Test implements Opcodes {
    private static final String TRACKED = "net/minecraft/server/level/ChunkMap$TrackedEntity", SET = "Ljava/util/Set;";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_16_5/migrate/TrackedPlayers1165";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;", PLAYER = "Lnet/minecraft/server/level/ServerPlayer;";

    private static ClassNode mixin(int access) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = access;
        n.name = "m/TrackerMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("targets", new ArrayList<Object>(List.of(TRACKED))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** A tracking mixin: {@code @Shadow Set<ServerPlayer> seenBy} and a head injection into updatePlayer that adds the player. */
    private static ClassNode trackerMixin() {
        ClassNode n = mixin(ACC_PUBLIC | ACC_ABSTRACT);
        FieldNode f = new FieldNode(ACC_PRIVATE, "seenBy", SET, null, null);
        f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(f);
        MethodNode m = new MethodNode(ACC_PRIVATE, "track", "(" + PLAYER + CI + ")V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, n.name, "seenBy", SET));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, "java/util/Set", "add", "(Ljava/lang/Object;)Z", true));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 2;
        m.maxLocals = 3;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("updatePlayer(" + PLAYER + ")V")), "at", new ArrayList<Object>(List.of(at)), "cancellable", true));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        n.methods.add(m);
        return n;
    }

    private static List<String> accesses(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) for (AbstractInsnNode in : m.instructions) {
            if (in instanceof FieldInsnNode f) out.add(f.owner + "." + f.name);
            if (in instanceof MethodInsnNode c && c.getOpcode() == INVOKESTATIC) out.add(c.owner + "." + c.name + c.desc);
        }
        return out;
    }

    @Test
    void aMixinsShadowReadsThePlayersUpTo1165() {
        for (String version : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5")) {
            ClassNode n = trackerMixin();
            Mixin1201.Stats st = new Mixin1201.Stats();
            Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(version), st);
            assertEquals(List.of(HELPER + ".seenBy(L" + TRACKED + ";)" + SET), accesses(n), version);
            assertTrue(n.fields.isEmpty(), "the shadow goes: nothing reads the raw set");
            assertEquals(1, n.methods.size(), String.valueOf(st.repair.notes));
        }
    }

    @Test
    void since117TheFieldHoldsWhatTheModExpects() {
        for (String version : List.of("1.17.1", "1.18.2", "1.19.2", "1.20.1")) {
            ClassNode n = trackerMixin();
            Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(version), new Mixin1201.Stats());
            assertEquals(List.of(n.name + ".seenBy"), accesses(n), version);
            assertEquals(1, n.fields.size(), version);
        }
    }

    @Test
    void anAccessorsCallersGetTheView() {
        ClassNode n = mixin(ACC_PUBLIC | ACC_ABSTRACT | ACC_INTERFACE);
        MethodNode get = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "getSeenBy", "()" + SET, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", "seenBy"));
        get.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(get);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);

        ClassNode user = new ClassNode();
        user.version = V17;
        user.access = ACC_PUBLIC;
        user.name = "m/User";
        user.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "seen", "(Ljava/lang/Object;)" + SET, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new TypeInsnNode(CHECKCAST, n.name));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, n.name, "getSeenBy", "()" + SET, true));
        m.instructions.add(new InsnNode(ARETURN));
        user.methods.add(m);
        Mixin1201.redirectStandIns(List.of(user), st);
        assertTrue(accesses(user).contains(HELPER + ".seenBy(L" + TRACKED + ";)" + SET), String.valueOf(accesses(user)));
        for (MethodNode x : user.methods) for (AbstractInsnNode in : x.instructions) {
            if (in instanceof MethodInsnNode c) assertTrue(c.getOpcode() != INVOKEINTERFACE, c.owner + "." + c.name);
        }
    }

    @Test
    void theOtherPlayerSetsHaveRows() {
        String stream = "net/minecraft/server/level/PlayerMap.getPlayers(J)Ljava/util/stream/Stream;";
        for (String version : List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1")) assertNotNull(Mc1201Tables.forSource(version).calls.get(stream), version);
        assertNull(Mc1201Tables.forSource("1.18.2").calls.get(stream));
        String tracking = "net/minecraft/server/level/ServerEntity.$get$field_73134_o()" + SET;
        assertNotNull(Mc1201Tables.forSource("1.13.2").calls.get(tracking));
        assertNull(Mc1201Tables.forSource("1.14.4").calls.get(tracking));
    }

    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;", MODIFY_ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    private static final String LISTENER = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;", CONNECTION = "Lnet/minecraft/server/network/ServerPlayerConnection;";
    private static final String PACKET = "Lnet/minecraft/network/protocol/Packet;", SEND = "send(" + PACKET + ")V", OBJ = "Ljava/lang/Object;";

    private static ClassNode hook(String annotation, String desc, String method, String target, String version) {
        ClassNode n = mixin(ACC_PUBLIC | ACC_ABSTRACT);
        MethodNode m = new MethodNode(ACC_PRIVATE, "hook", desc, null, null);
        org.objectweb.asm.Type ret = org.objectweb.asm.Type.getReturnType(desc);
        if (ret.getSort() == org.objectweb.asm.Type.VOID) m.instructions.add(new InsnNode(RETURN));
        else {
            m.instructions.add(ret.getSort() == org.objectweb.asm.Type.OBJECT ? new VarInsnNode(ALOAD, 1) : new InsnNode(ICONST_1));
            m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        }
        m.maxStack = 1;
        m.maxLocals = 5;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        AnnotationNode a = new AnnotationNode(annotation);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(method)), "at", at));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(version), st);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        return n;
    }

    /** The method carrying the injector, and that injector's point. */
    private static MethodNode carrier(ClassNode n) {
        return n.methods.stream().filter(m -> m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty()).findFirst().orElseThrow();
    }

    private static Object point(MethodNode m) {
        List<Object> v = m.visibleAnnotations.get(0).values;
        Object at = v.get(v.indexOf("at") + 1);
        AnnotationNode p = (AnnotationNode) (at instanceof List<?> l ? l.get(0) : at);
        return p.values.get(p.values.indexOf("target") + 1);
    }

    /** A 1.15 mod redirects the send of both broadcasts: only the one that goes through the set has another receiver now. */
    @Test
    void aRedirectedSendFollowsTheConnection() {
        ClassNode n = hook(REDIRECT, "(" + LISTENER + PACKET + ")V", "broadcast(" + PACKET + ")V", LISTENER + SEND, "1.15.2");
        MethodNode m = carrier(n);
        assertEquals("(" + CONNECTION + PACKET + ")V", m.desc);
        assertEquals(CONNECTION + SEND, point(m));
        assertEquals(2, n.methods.size());
        assertTrue(verifies(n));

        n = hook(REDIRECT, "(" + LISTENER + PACKET + ")V", "broadcastAndSend(" + PACKET + ")V", LISTENER + SEND, "1.15.2");
        assertEquals(1, n.methods.size());
        assertEquals(LISTENER + SEND, point(carrier(n)));
    }

    @Test
    void hooksOfTheSetsCallsGetPlayers() {
        ClassNode n = hook(REDIRECT, "(" + SET + OBJ + ")Z", "updatePlayer(" + PLAYER + ")V", "Ljava/util/Set;add(Ljava/lang/Object;)Z", "1.16.5");
        assertEquals(List.of(HELPER + ".players(" + SET + ")" + SET, HELPER + ".player(" + OBJ + ")" + OBJ), accesses(n));
        assertTrue(verifies(n));
        n = hook(MODIFY_ARG, "(" + OBJ + ")" + OBJ, "updatePlayer(" + PLAYER + ")V", "Ljava/util/Set;add(Ljava/lang/Object;)Z", "1.16.5");
        assertEquals(List.of(HELPER + ".player(" + OBJ + ")" + OBJ, HELPER + ".tracked(" + OBJ + ")" + OBJ), accesses(n));
        assertTrue(verifies(n));
        // since 1.17 the mod means connections
        n = hook(REDIRECT, "(" + SET + OBJ + ")Z", "updatePlayer(" + PLAYER + ")V", "Ljava/util/Set;add(Ljava/lang/Object;)Z", "1.20.1");
        assertEquals(List.of(), accesses(n));
        assertEquals(1, n.methods.size());
    }

    private static boolean verifies(ClassNode n) {
        for (MethodNode m : n.methods) {
            try {
                new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(n.name, m);
            } catch (org.objectweb.asm.tree.analysis.AnalyzerException e) {
                throw new AssertionError(m.name + m.desc, e);
            }
        }
        return true;
    }

    /**
     * The library that puts Fabric's API on Forge 1.20.1 shadows the block colour map by delegate and looks blocks up with it; 1.21.1's map has the blocks
     * as keys, so the read is of the view that takes delegates.
     */
    @Test
    void aShadowedColourMapIsReadByDelegate() {
        for (String[] colours : new String[][] {{"net/minecraft/client/color/block/BlockColors", "blockColors", "blockColorsByHolder"},
                {"net/minecraft/client/color/item/ItemColors", "itemColors", "itemColorsByHolder"}}) {
            ClassNode n = mixin(ACC_PUBLIC | ACC_ABSTRACT);
            n.invisibleAnnotations.get(0).values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(org.objectweb.asm.Type.getObjectType(colours[0])))));
            FieldNode f = new FieldNode(ACC_PRIVATE, colours[1], "Ljava/util/Map;", null, null);
            f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
            n.fields.add(f);
            MethodNode m = new MethodNode(ACC_PUBLIC, "get", "(Ljava/lang/Object;)Ljava/lang/Object;", null, null);
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new FieldInsnNode(GETFIELD, n.name, colours[1], "Ljava/util/Map;"));
            m.instructions.add(new VarInsnNode(ALOAD, 1));
            m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, "java/util/Map", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", true));
            m.instructions.add(new InsnNode(ARETURN));
            m.maxStack = m.maxLocals = 2;
            n.methods.add(m);
            Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.20.1"), new Mixin1201.Stats());
            assertEquals(1, accesses(n).size());
            assertTrue(accesses(n).get(0).contains("ClientCompat." + colours[2] + "(L" + colours[0] + ";)"), accesses(n).get(0));
            assertTrue(n.fields.isEmpty());
        }
    }
}
