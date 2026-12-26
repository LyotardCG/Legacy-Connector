package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Level events keep the numbers of the mod's version inside its code (runtime {@code v1_20_1/migrate/LevelEvents1201} lists what changed). Before
 * every {@code levelEvent} call of a level the runtime makes the number and data 1.21.1's; the call itself stays, so another mod's hook of it finds it; a mod's own {@code levelEvent} override (a level that
 * wraps another one) gets the game's event translated back at its head, so what it compares, sends or hands on is what it was written for. A table row
 * cannot do this: it leaves a call on the mod's own level class alone, and the override behind it would translate what never was translated.
 * A mixin into a level or the level renderer counts as one of them: its calls of the shadowed method, and a {@code levelEvent} it puts in the target's place.
 * Its hooks are {@link LevelEventHooks1201}'s, once their targets have 1.21.1's names.
 */
final class LevelEvents1201Pass implements Opcodes {
    static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/LevelEvents1201";
    private static final String ACCESSOR = "net/minecraft/world/level/LevelAccessor";
    static final String PACKET = "net/minecraft/network/protocol/game/ClientboundLevelEventPacket";
    static final String RENDERER = "net/minecraft/client/renderer/LevelRenderer";
    static final String POS = "Lnet/minecraft/core/BlockPos;";
    static final String PLAYER = "Lnet/minecraft/world/entity/player/Player;";
    private static final String PLAIN = "(I" + POS + "I)V", WITH_PLAYER = "(" + PLAYER + "I" + POS + "I)V";

    private LevelEvents1201Pass() {}

    /**
     * Rewrites the calls and overrides of {@code node}; answers how many. {@code era}: see {@link #era}.
     */
    static int apply(ClassNode node, Mc1201Hierarchy hierarchy, int era) {
        int changes = 0;
        List<String> targets = targets(node);
        boolean intoLevel = targets.stream().anyMatch(t -> isLevel(t, hierarchy)), intoRenderer = targets.contains(RENDERER);
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode call)) continue;
                // javac names the mixin itself as the owner of a method it shadows
                boolean own = call.owner.equals(node.name) && call.getOpcode() != INVOKESTATIC;
                if (isPacket(call) || isRenderer(call) || own && intoRenderer && isLevelEvent(call.name, call.desc)) {
                    translated(m, call, era, NONE);
                    changes++;
                    continue;
                }
                if (!isLevelEvent(call.name, call.desc) || !isLevel(call.owner, hierarchy) && !(own && intoLevel)) continue;
                translated(m, call, era, call.getOpcode() == INVOKESPECIAL ? SELF : RECEIVER);
                changes++;
            }
            if ((m.access & (ACC_STATIC | ACC_ABSTRACT)) == 0 && isLevelEvent(m.name, m.desc)) {
                boolean level = isLevel(node.name, hierarchy);
                // (a mixin's method of the target's name and shape takes its place, with @Overwrite or without)
                if (level || (intoLevel || intoRenderer) && !shadowOrHook(m)) {
                    override(m, level || !intoRenderer, era);
                    changes++;
                }
            }
        }
        return changes;
    }

    private static boolean isLevelEvent(String name, String desc) {
        return name.equals("levelEvent") && (desc.equals(PLAIN) || desc.equals(WITH_PLAYER));
    }

    private static boolean isLevel(String owner, Mc1201Hierarchy hierarchy) {
        return owner.equals(ACCESSOR) || hierarchy.isSubclassOf(owner, ACCESSOR);
    }

    /** A packet the mod sends itself: the client hands its number and data to the level as they are. */
    private static boolean isPacket(MethodInsnNode call) {
        return call.owner.equals(PACKET) && call.name.equals("<init>") && call.desc.equals("(I" + POS + "IZ)V");
    }

    private static boolean isRenderer(MethodInsnNode call) {
        return call.owner.equals(RENDERER) && call.getOpcode() == INVOKEVIRTUAL && isLevelEvent(call.name, call.desc);
    }

    /** Which level the numbers are asked of: none is at hand, the method's own ({@code super.levelEvent(...)}), the one the call is made on. */
    private static final int NONE = 0, SELF = 1, RECEIVER = 2;

    /** The number and data become the game's, the call stays. */
    private static void translated(MethodNode m, MethodInsnNode call, int era, int of) {
        int data = m.maxLocals, pos = data + 1, type = data + 2, global = data + 3, player = data + 3, level = data + 4;
        boolean packet = isPacket(call), withPlayer = of == RECEIVER && call.desc.equals(WITH_PLAYER);
        m.maxLocals += of == RECEIVER ? 5 : packet ? 4 : 3;
        InsnList l = new InsnList();
        if (packet) l.add(new VarInsnNode(ISTORE, global));
        l.add(new VarInsnNode(ISTORE, data));
        l.add(new VarInsnNode(ASTORE, pos));
        l.add(new VarInsnNode(ISTORE, type));
        if (of == RECEIVER) {
            if (withPlayer) l.add(new VarInsnNode(ASTORE, player));
            l.add(new InsnNode(DUP));
            l.add(new VarInsnNode(ASTORE, level));
            if (withPlayer) l.add(new VarInsnNode(ALOAD, player));
        }
        l.add(level(of, level));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(new VarInsnNode(ILOAD, data));
        l.add(flag(era));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "gameType", "(L" + ACCESSOR + ";III)I", false));
        l.add(new VarInsnNode(ALOAD, pos));
        l.add(level(of, level));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(new VarInsnNode(ILOAD, data));
        l.add(flag(era));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "gameData", "(L" + ACCESSOR + ";III)I", false));
        if (packet) l.add(new VarInsnNode(ILOAD, global));
        m.instructions.insertBefore(call, l);
        m.maxStack += 4;
    }

    private static AbstractInsnNode level(int of, int slot) {
        return of == NONE ? new InsnNode(ACONST_NULL) : new VarInsnNode(ALOAD, of == SELF ? 0 : slot);
    }

    /** The runtime's number for a mod's version: 0 for 1.20.1, 1 for 1.17.1 to 1.19.2, 2 for 1.16.5, 3 for 1.15.2 and older. */
    static int era(String source) {
        var chain = ForwardStage.chainFrom(source);
        return chain.contains(ForwardStage.A0_1152) ? 3 : chain.contains(ForwardStage.A1_1165) ? 2 : chain.contains(ForwardStage.C_1192) ? 1 : 0;
    }

    /** The head of a mod's override: number and data as the mod's version had them. */
    private static void override(MethodNode m, boolean self, int era) {
        int type = m.desc.equals(PLAIN) ? 1 : 2;
        toMod(m, type, type + 2, self, era);
    }

    /** The classes a mixin goes into, none for another class. */
    private static List<String> targets(ClassNode node) {
        AnnotationNode mixin = Mixin1201.find(node.invisibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null) mixin = Mixin1201.find(node.visibleAnnotations, Mixin1201.MIXIN);
        return mixin == null ? List.of() : Mixin1201.targets(mixin);
    }

    static List<AnnotationNode> annotations(MethodNode m) {
        List<AnnotationNode> out = new ArrayList<>();
        if (m.visibleAnnotations != null) out.addAll(m.visibleAnnotations);
        if (m.invisibleAnnotations != null) out.addAll(m.invisibleAnnotations);
        return out;
    }

    /** A mixin method that stands for the target's own, or one an injector calls. */
    private static boolean shadowOrHook(MethodNode m) {
        return annotations(m).stream().anyMatch(a -> a.desc.equals("Lorg/spongepowered/asm/mixin/Shadow;") || a.desc.contains("/mixin/injection/") || a.desc.contains("/mixinextras/injector/"));
    }

    /** The head of {@code m}: number and data in these slots become the mod's. {@code self}: the method is a level's. */
    static void toMod(MethodNode m, int type, int data, boolean self, int era) {
        InsnList l = new InsnList();
        l.add(self ? new VarInsnNode(ALOAD, 0) : new InsnNode(ACONST_NULL));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(new VarInsnNode(ILOAD, data));
        l.add(flag(era));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "modData", "(L" + ACCESSOR + ";III)I", false));
        l.add(new VarInsnNode(ISTORE, data));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(flag(era));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "modType", "(II)I", false));
        l.add(new VarInsnNode(ISTORE, type));
        m.instructions.insert(l);
        m.maxStack = Math.max(m.maxStack, 4);
    }

    static InsnNode flag(int value) {
        return new InsnNode(ICONST_0 + value);
    }
}
