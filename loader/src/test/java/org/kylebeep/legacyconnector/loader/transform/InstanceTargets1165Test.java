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
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.16.5 mixin hooks of methods later versions reshaped: a block entity's instance {@code tick()} became static with the block entity as a parameter
 * ({@code InstanceToStatic}), and the rows for {@code onTake}, {@code onChunkLoaded}, {@code getSkyColor}, {@code configurePackRepository} and
 * {@code playerLoadedChunk}.
 */
class InstanceTargets1165Test implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String PISTON = "net/minecraft/world/level/block/piston/PistonMovingBlockEntity";
    private static final String BEACON = "net/minecraft/world/level/block/entity/BeaconBlockEntity";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String LEVEL = "Lnet/minecraft/world/level/Level;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** A handler that reads the mixin instance and returns a default. */
    private static MethodNode handler(ClassNode n, String desc, int access) {
        MethodNode m = new MethodNode(access, "hook", desc, null, null);
        if ((access & ACC_STATIC) == 0) {
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new MethodInsnNode(INVOKESTATIC, "m/Hooks", "seen", "(Ljava/lang/Object;)V", false));
        }
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.VOID) m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        m.maxLocals = 12;
        m.maxStack = 4;
        n.methods.add(m);
        return m;
    }

    private static AnnotationNode at(Object... values) {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of(values));
        return at;
    }

    private static void annotate(MethodNode m, String type, List<Object> methods, Object... more) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/" + type + ";");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(methods)));
        a.values.addAll(List.of(more));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        return st;
    }

    /** Selector of the injector on {@code m}, or null when it has none. */
    private static Object selectors(MethodNode m) {
        for (List<AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l != null) for (AnnotationNode a : l) if (a.desc.contains("/injection/") && a.values != null) return a.values.get(a.values.indexOf("method") + 1);
        }
        return null;
    }

    private static MethodNode withSelector(ClassNode n, String selector) {
        return n.methods.stream().filter(m -> selectors(m) instanceof List<?> l && l.contains(selector)).findFirst()
                .orElseThrow(() -> new AssertionError("no handler of " + selector + " in " + n.methods.stream().map(m -> m.name + m.desc + " " + selectors(m)).toList()));
    }

    private static boolean calls(MethodNode m, String name) {
        for (var i : m.instructions) if (i instanceof MethodInsnNode c && c.name.equals(name)) return true;
        return false;
    }

    @Test
    void aTickHookThatReadsItsBlockEntityGetsAStaticBridge() {
        ClassNode n = mixin(PISTON);
        annotate(handler(n, "(" + CI + ")V", ACC_PRIVATE), "Inject", List.of("tick()V"), "at", at("value", "TAIL"));
        run(n);
        String tick = "(" + LEVEL + POS + STATE + "L" + PISTON + ";)V";
        MethodNode b = withSelector(n, "tick" + tick);
        assertTrue((b.access & ACC_STATIC) != 0);
        assertEquals("(" + LEVEL + POS + STATE + "L" + PISTON + ";" + CI + ")V", b.desc);
        assertEquals(3, ((VarInsnNode) b.instructions.getFirst()).var, "the handler runs on the block entity");
        assertTrue(calls(b, "hook"));
        MethodNode old = n.methods.stream().filter(m -> m.name.equals("hook")).findFirst().orElseThrow();
        assertEquals(0, old.access & ACC_STATIC, "the mod's handler stays an instance method");
        assertEquals(null, selectors(old));
    }

    @Test
    void aRedirectOfTickAndAnInstanceMethodIsSplitBetweenBridgeAndHandler() {
        // the handler serves tick (static now) and finalTick (still an instance method)
        ClassNode n = mixin(PISTON);
        annotate(handler(n, "(" + LEVEL + POS + STATE + "I)Z", ACC_PRIVATE), "Redirect", List.of("tick()V", "finalTick()V"),
                "at", at("value", "INVOKE", "target", "Lnet/minecraft/world/level/Level;setBlock(" + POS + STATE + "I)Z"));
        run(n);
        MethodNode b = withSelector(n, "tick(" + LEVEL + POS + STATE + "L" + PISTON + ";)V");
        assertEquals("(" + LEVEL + POS + STATE + "I" + LEVEL + POS + STATE + "L" + PISTON + ";)Z", b.desc);
        assertEquals(7, ((VarInsnNode) b.instructions.getFirst()).var);
        assertEquals("hook", withSelector(n, "finalTick()V").name);
    }

    @Test
    void aConstantOfTickKeepsItsHandler() {
        ClassNode n = mixin(BEACON);
        AnnotationNode zero = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Constant;");
        zero.values = new ArrayList<>(List.of("intValue", 0));
        annotate(handler(n, "(I)I", ACC_PUBLIC), "ModifyConstant", List.of("tick()V"), "constant", new ArrayList<Object>(List.of(zero)));
        run(n);
        MethodNode b = withSelector(n, "tick(" + LEVEL + POS + STATE + "L" + BEACON + ";)V");
        assertEquals("(I" + LEVEL + POS + STATE + "L" + BEACON + ";)I", b.desc);
    }

    @Test
    void aLostParameterNobodyReadsIsLeftOutAndAReadOneIsNot() {
        // 1.16 ThrownPotion.dowseFire(pos, direction): 1.17 dropped the direction
        String potion = "net/minecraft/world/entity/projectile/ThrownPotion", side = "Lnet/minecraft/core/Direction;";
        ClassNode n = mixin(potion);
        annotate(handler(n, "(" + POS + side + CI + ")V", ACC_PRIVATE), "Inject", List.of("dowseFire(" + POS + side + ")V"), "at", at("value", "HEAD"));
        run(n);
        MethodNode w = withSelector(n, "dowseFire(" + POS + ")V");
        assertEquals("(" + POS + CI + ")V", w.desc);
        assertTrue(calls(w, "hook"));

        ClassNode reads = mixin(potion);
        MethodNode h = handler(reads, "(" + POS + side + CI + ")V", ACC_PRIVATE);
        h.instructions.insert(new MethodInsnNode(INVOKESTATIC, "m/Hooks", "seen", "(Ljava/lang/Object;)V", false));
        h.instructions.insert(new VarInsnNode(ALOAD, 2));
        annotate(h, "Inject", List.of("dowseFire(" + POS + side + ")V"), "at", at("value", "HEAD"));
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(reads, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertTrue(reads.methods.stream().noneMatch(m -> m.name.endsWith("$lcLost")), "a direction the handler reads has no value to give");
    }

    @Test
    void theRowsOfReshapedMethodsServeTheOldHandlers() {
        String stack = "Lnet/minecraft/world/item/ItemStack;", player = "Lnet/minecraft/world/entity/player/Player;";
        ClassNode slot = mixin("net/minecraft/world/inventory/GrindstoneMenu$4");
        annotate(handler(slot, "(" + player + stack + CIR + ")V", ACC_PRIVATE), "Inject", List.of("onTake(" + player + stack + ")" + stack), "at", at("value", "RETURN"));
        run(slot);
        assertNotNull(withSelector(slot, "onTake(" + player + stack + ")V"));

        ClassNode anvil = mixin("net/minecraft/world/inventory/AnvilMenu");
        annotate(handler(anvil, "(" + player + "I)V", ACC_PRIVATE), "Redirect", List.of("onTake(" + player + stack + ")" + stack),
                "at", at("value", "INVOKE", "target", player + "giveExperienceLevels(I)V"));
        run(anvil);
        assertNotNull(withSelector(anvil, "onTake(" + player + stack + ")V"));

        ClassNode level = mixin("net/minecraft/client/multiplayer/ClientLevel");
        annotate(handler(level, "(II" + CI + ")V", ACC_PRIVATE), "Inject", List.of("onChunkLoaded(II)V"), "at", at("value", "HEAD"));
        run(level);
        MethodNode loaded = withSelector(level, "onChunkLoaded(Lnet/minecraft/world/level/ChunkPos;)V");
        assertTrue(calls(loaded, "chunkX") && calls(loaded, "chunkZ"));

        ClassNode sky = mixin("net/minecraft/client/multiplayer/ClientLevel");
        String vec = "Lnet/minecraft/world/phys/Vec3;";
        annotate(handler(sky, "(" + POS + "F" + CIR + ")V", ACC_PRIVATE), "Inject", List.of("getSkyColor(" + POS + "F)" + vec), "at", at("value", "HEAD"), "cancellable", true);
        run(sky);
        assertTrue(calls(withSelector(sky, "getSkyColor(" + vec + "F)" + vec), "blockAt"));
    }

    @Test
    void serverHooksOfPacksAndChunksFollowTheirMethods() {
        String repo = "Lnet/minecraft/server/packs/repository/PackRepository;", packs = "Lnet/minecraft/world/level/DataPackConfig;";
        String config = "Lnet/minecraft/world/level/WorldDataConfiguration;";
        ClassNode server = mixin("net/minecraft/server/MinecraftServer");
        annotate(handler(server, "(" + repo + packs + "Z" + CIR + ")V", ACC_PRIVATE | ACC_STATIC), "Inject",
                List.of("configurePackRepository(" + repo + packs + "Z)" + packs), "at", at("value", "HEAD"));
        run(server);
        assertTrue(calls(withSelector(server, "configurePackRepository(" + repo + config + "ZZ)" + config), "dataPacksOf"));

        String sp = "Lnet/minecraft/server/level/ServerPlayer;", chunk = "Lnet/minecraft/world/level/chunk/LevelChunk;", pk = "[Lnet/minecraft/network/protocol/Packet;";
        ClassNode map = mixin("net/minecraft/server/level/ChunkMap");
        MethodNode h = handler(map, "(" + sp + pk + chunk + CI + ")V", ACC_PRIVATE);
        h.instructions.clear();
        h.instructions.add(new InsnNode(RETURN));
        annotate(h, "Inject", List.of("playerLoadedChunk(" + sp + pk + chunk + ")V"), "at", at("value", "TAIL"));
        run(map);
        assertEquals(List.of("net/minecraft/server/network/PlayerChunkSender"), Mixin1201.targetsOf(map));
        MethodNode sent = withSelector(map, "sendChunk(Lnet/minecraft/server/network/ServerGamePacketListenerImpl;Lnet/minecraft/server/level/ServerLevel;" + chunk + ")V");
        assertTrue((sent.access & ACC_STATIC) != 0 && calls(sent, "connectionPlayer"));
    }
}
