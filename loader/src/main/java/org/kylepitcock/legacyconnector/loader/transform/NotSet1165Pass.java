package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * Forward stage A1 (1.16.5 to 1.17.1): {@code GameType.NOT_SET} as a map key. 1.17 dropped the constant and answers null where 1.16 answered it
 * (mc-fields.tsv: the field reads null), which keeps 1.16's comparisons ({@code mode == NOT_SET} is a null check). A table from game mode to a
 * mod's own mode built with {@code map.put(GameType.NOT_SET, x)} in an {@code EnumMap} would throw on the null key, in the class's static
 * initializer; such a {@code put}, whose key is the constant read, goes to {@code OtherMc1165.putNotSet}, which leaves the entry out of a map
 * refusing null keys. Names are the host's (the field row applies after this pass).
 */
final class NotSet1165Pass {
    static final String GAME_TYPE = "net/minecraft/world/level/GameType";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_16_5/migrate/OtherMc1165";
    static final String HELPER_DESC = "(Ljava/util/Map;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
    static final String PUT_DESC = "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";

    private NotSet1165Pass() {}

    static boolean isNotSet(AbstractInsnNode in) {
        return in instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC && f.owner.equals(GAME_TYPE) && f.name.equals("NOT_SET");
    }

    static boolean isMapPut(MethodInsnNode call) {
        if (!call.name.equals("put") || !call.desc.equals(PUT_DESC)) return false;
        return call.getOpcode() == Opcodes.INVOKEINTERFACE ? call.owner.equals("java/util/Map")
                : call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.owner.startsWith("java/util/") && call.owner.endsWith("Map");
    }

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            boolean reads = false;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null && !reads; in = in.getNext()) reads = isNotSet(in);
            if (!reads) continue;
            Frame<SourceValue>[] frames;
            try {
                frames = new Analyzer<>(new SourceInterpreter()).analyze(node.name, m);
            } catch (AnalyzerException | RuntimeException e) {
                continue;
            }
            AbstractInsnNode[] insns = m.instructions.toArray();
            for (int i = 0; i < insns.length; i++) {
                if (!(insns[i] instanceof MethodInsnNode call) || !isMapPut(call) || frames[i] == null) continue;
                Frame<SourceValue> f = frames[i];
                SourceValue key = f.getStack(f.getStackSize() - 2);
                if (key.insns.isEmpty() || !key.insns.stream().allMatch(NotSet1165Pass::isNotSet)) continue;
                call.setOpcode(Opcodes.INVOKESTATIC);
                call.owner = HELPER;
                call.name = "putNotSet";
                call.desc = HELPER_DESC;
                call.itf = false;
                n++;
            }
        }
        return n;
    }
}
