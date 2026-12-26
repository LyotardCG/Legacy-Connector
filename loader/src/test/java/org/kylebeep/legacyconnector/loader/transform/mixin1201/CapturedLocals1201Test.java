package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** Handlers whose captured locals 1.21.1's method body holds elsewhere ({@code Y} rows) and points that count jumps ({@code J} rows). */
class CapturedLocals1201Test {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String TRACKED = "net/minecraft/server/level/ChunkMap$TrackedEntity", PLAYER = "Lnet/minecraft/server/level/ServerPlayer;";
    private static final String VEC = "Lnet/minecraft/world/phys/Vec3;";

    private static ClassNode mixin(int access, String desc, AnnotationNode a) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT;
        n.name = "m/Mixin";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(access, "hook", desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 40;
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return n;
    }

    private static AnnotationNode inject(String method) {
        AnnotationNode a = new AnnotationNode(INJECT);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(method)), "locals",
                new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILSOFT"}));
        return a;
    }

    /** The wrapper the injector moved to, after the bytecode was verified. */
    private static MethodNode moved(ClassNode n, String target) throws Exception {
        AnnotationNode a = n.methods.get(0).visibleAnnotations.get(0);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(CapturedLocals1201.apply(n, List.of(target), counts));
        assertEquals(1, counts.repaired);
        MethodNode w = n.methods.get(1);
        assertEquals(List.of(a), w.visibleAnnotations);
        new Analyzer<>(new BasicVerifier()).analyze(n.name, w);
        n.accept(new ClassWriter(0));
        assertFalse(CapturedLocals1201.apply(n, List.of(target), counts), "a moved handler fits 1.21.1");
        return w;
    }

    private static List<Integer> loads(MethodNode m) {
        List<Integer> out = new ArrayList<>();
        for (var i : m.instructions) if (i instanceof VarInsnNode v) out.add(v.var);
        return out;
    }

    @Test
    void aCameraModsRangeHookGetsTheRangeAndNotTheViewDistance() throws Exception {
        ClassNode n = mixin(Opcodes.ACC_PRIVATE, "(" + PLAYER + CI + VEC + "D)V", inject("updatePlayer"));
        MethodNode w = moved(n, TRACKED);
        assertEquals("(" + PLAYER + CI + VEC + "ID)V", w.desc);
        assertEquals(List.of(0, 1, 2, 3, 5), loads(w)); // this, player, callback, Vec3, the double past the int
    }

    @Test
    void swappedLocalsOfADispenserAndAPrefixOfThem() throws Exception {
        String head = "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;" + CI;
        String source = "Lnet/minecraft/core/dispenser/BlockSource;", tile = "Lnet/minecraft/world/level/block/entity/DispenserBlockEntity;";
        MethodNode w = moved(mixin(Opcodes.ACC_PUBLIC, head + source + tile + "ILnet/minecraft/world/item/ItemStack;)V", inject("dispenseFrom")),
                "net/minecraft/world/level/block/DispenserBlock");
        assertEquals(head + tile + source + "ILnet/minecraft/world/item/ItemStack;)V", w.desc);
        assertEquals(List.of(0, 1, 2, 3, 4, 6, 5, 7, 8), loads(w));
        MethodNode first = moved(mixin(Opcodes.ACC_PUBLIC, head + source + ")V", inject("dispenseFrom")), "net/minecraft/world/level/block/DispenserBlock");
        assertEquals(head + tile + source + ")V", first.desc);
    }

    @Test
    void theScrollAmountIsTheRawOneFromTheParameters() throws Exception {
        MethodNode w = moved(mixin(Opcodes.ACC_PRIVATE, "(JDD" + CI + "D)V", inject("onScroll")), "net/minecraft/client/MouseHandler");
        assertEquals("(JDD" + CI + ")V", w.desc);
        assertEquals(List.of(0, 1, 3, 5, 7, 3, 5), loads(w));
        MethodInsnNode helper = null;
        for (var i : w.instructions) if (i instanceof MethodInsnNode c && c.name.equals("scroll")) helper = c;
        assertNotNull(helper);
        assertEquals("(DD)D", helper.desc);
    }

    @Test
    void aStaticHandlerOfTheWorldLoaderGetsTheAccessBelowTheReloadableLayer() throws Exception {
        TargetRemap.LocalsMove row = TargetRemap.localsMoves("net/minecraft/server/WorldLoader", "load").get(0);
        StringBuilder d = new StringBuilder("(");
        for (Type t : Type.getArgumentTypes(row.desc())) d.append(t);
        d.append("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;");
        for (Type t : row.olds()) d.append(t);
        MethodNode w = moved(mixin(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, d + ")V", inject("load")), "net/minecraft/server/WorldLoader");
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 14), loads(w));
    }

    @Test
    void otherLocalsStayAsTheyAre() {
        ClassNode n = mixin(Opcodes.ACC_PRIVATE, "(" + PLAYER + CI + VEC + "I)V", inject("updatePlayer"));
        assertFalse(CapturedLocals1201.apply(n, List.of(TRACKED), new InjectionRepair.Counts()));
        assertEquals(1, n.methods.size());
    }

    @Test
    void aRenderHookThatNeverReadsItsLocalsCapturesNone() {
        // the row of GameRenderer.render keeps locals for the one list a Y row knows; another list would be refused by Mixin
        String host = "net/minecraft/client/renderer/GameRenderer", now = "(Lnet/minecraft/client/DeltaTracker;Z)V";
        HostIndex index = new HostIndex() {
            public boolean hasClass(String owner) { return host.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!host.equals(owner)) return null;
                return "render".equals(name) ? new Lookup(List.of(now), List.of(now), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String desc) { return host.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        AnnotationNode a = inject("render(FJZ)V");
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "TAIL"));
        a.values.addAll(List.of("at", new ArrayList<Object>(List.of(at))));
        ClassNode n = mixin(Opcodes.ACC_PRIVATE, "(FJZ" + CI + "IILcom/mojang/blaze3d/platform/Window;)V", a);
        n.methods.get(0).maxLocals = 9;
        InjectionRepair.run(n, List.of(host), index, java.util.Map.of(), new InjectionRepair.Counts());
        assertFalse(a.values.contains("locals"), a.values.toString());
        MethodNode hook = n.methods.stream().filter(m -> m.visibleAnnotations != null && m.visibleAnnotations.contains(a)).findFirst().orElseThrow();
        assertEquals("(Lnet/minecraft/client/DeltaTracker;Z" + CI + ")V", hook.desc);
    }

    @Test
    void theJumpThatTestsTheVisibleFlagIsTheThirdOfItsKind() {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "JUMP", "opcode", 153, "ordinal", 1));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyVariable;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("updatePlayer")), "at", at));
        ClassNode n = mixin(Opcodes.ACC_PUBLIC, "(Z)Z", a);
        n.methods.get(0).instructions.clear();
        assertTrue(CapturedLocals1201.apply(n, List.of(TRACKED), new InjectionRepair.Counts()));
        assertEquals(2, at.values.get(5));
        assertFalse(CapturedLocals1201.apply(n, List.of(TRACKED), new InjectionRepair.Counts()));
    }
}
