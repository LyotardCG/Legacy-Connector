package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * Forward stage A1 (1.16.5 to 1.17.1): 1.16's static {@code Level.isInWorldBounds(BlockPos)} and {@code Level.isOutsideBuildHeight(BlockPos|int)}.
 * In 1.16 every level was 0 to 255 high, so the checks needed no level; 1.17 gave each level its own height and made them instance methods. A call
 * goes to {@code Misc1165} with the level the calling method holds at the call, so the answer is that level's height, as 1.16's was the (only)
 * height of every level:
 * <ul>
 * <li>a local of a level-like type at the call (a level, block getter, chunk: LevelHeightAccessor since 1.17; a use or placement context; a block
 * entity or entity), the lowest slot first, so a parameter wins: a block's {@code pullDown(World, pos)}, a feature's {@code place(ISeedReader, ..)},
 * a command's level looked up into a local;</li>
 * <li>else a field of a level-like type that the class declares, read from {@code this} (a tool's {@code level});</li>
 * <li>else {@code this} and the other object locals, as an array the helper searches at run time (an item's hook given a mod's tile interface,
 * which is a block entity at run time);</li>
 * <li>a static method on numbers only calls the level-less helper, which answers the overworld's height.</li>
 * </ul>
 * The local types come from a frame analysis at the call, so a slot reassigned on some path to the call is not taken. Names are the host's (the
 * call rows apply after this pass, so a call rewritten here no longer matches the level-less row).
 */
final class LevelHeight1165Pass {
    static final String LEVEL = "net/minecraft/world/level/Level";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_16_5/migrate/Misc1165";
    static final String POS = "Lnet/minecraft/core/BlockPos;";
    /** 1.21.1 types whose value has a level height ({@code Misc1165.heightOf} answers it at run time). */
    static final Set<String> LEVEL_LIKE = Set.of(
            "net/minecraft/world/level/Level", "net/minecraft/world/level/LevelReader", "net/minecraft/world/level/LevelAccessor",
            "net/minecraft/world/level/WorldGenLevel", "net/minecraft/world/level/BlockGetter", "net/minecraft/world/level/CommonLevelAccessor",
            "net/minecraft/world/level/ServerLevelAccessor", "net/minecraft/world/level/LevelHeightAccessor", "net/minecraft/world/level/CollisionGetter",
            "net/minecraft/world/level/BlockAndTintGetter", "net/minecraft/world/level/SignalGetter", "net/minecraft/server/level/ServerLevel",
            "net/minecraft/server/level/WorldGenRegion", "net/minecraft/client/multiplayer/ClientLevel", "net/minecraft/world/level/chunk/ChunkAccess",
            "net/minecraft/world/level/chunk/LevelChunk", "net/minecraft/world/level/chunk/ProtoChunk", "net/minecraft/world/item/context/UseOnContext",
            "net/minecraft/world/item/context/BlockPlaceContext", "net/minecraft/world/item/context/DirectionalPlaceContext",
            "net/minecraft/world/level/block/entity/BlockEntity", "net/minecraft/world/entity/Entity", "net/minecraft/world/entity/LivingEntity",
            "net/minecraft/world/entity/player/Player", "net/minecraft/server/level/ServerPlayer");

    private LevelHeight1165Pass() {}

    static boolean isTarget(AbstractInsnNode in) {
        return in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESTATIC && c.owner.equals(LEVEL)
                && ((c.name.equals("isInWorldBounds") && c.desc.equals("(" + POS + ")Z"))
                || (c.name.equals("isOutsideBuildHeight") && (c.desc.equals("(" + POS + ")Z") || c.desc.equals("(I)Z"))));
    }

    /** BasicInterpreter keeping the declared type of every object value (BasicValue.REFERENCE_VALUE hides it); different types merge to unknown. */
    private static final class TypedInterpreter extends BasicInterpreter {
        TypedInterpreter() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            if (type != null && (type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY)) return new BasicValue(type);
            return super.newValue(type);
        }

        @Override
        public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            if (a.isReference() && b.isReference()) return BasicValue.REFERENCE_VALUE;
            return BasicValue.UNINITIALIZED_VALUE;
        }
    }

    private static String objectType(BasicValue v) {
        // "null": the type of aconst_null (a slot cleared on the way to the call)
        return v != null && v.getType() != null && v.getType().getSort() == Type.OBJECT && !v.getType().getInternalName().equals("null")
                ? v.getType().getInternalName() : null;
    }

    static int apply(ClassNode node) {
        int n = 0;
        // the class's own fields of a level-like type (a tool's level, a helper's world)
        String levelField = null, levelFieldDesc = null;
        for (FieldNode f : node.fields) {
            Type t = Type.getType(f.desc);
            if ((f.access & Opcodes.ACC_STATIC) == 0 && t.getSort() == Type.OBJECT && LEVEL_LIKE.contains(t.getInternalName())) {
                levelField = f.name;
                levelFieldDesc = f.desc;
                break;
            }
        }
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            boolean any = false;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null && !any; in = in.getNext()) any = isTarget(in);
            if (!any) continue;
            Frame<BasicValue>[] frames;
            try {
                frames = new Analyzer<>(new TypedInterpreter()).analyze(node.name, m);
            } catch (AnalyzerException | RuntimeException e) {
                continue;
            }
            boolean isStatic = (m.access & Opcodes.ACC_STATIC) != 0;
            // in a constructor this may still be uninitialized at the call (a call in the arguments of super(...)): neither this nor its field
            boolean thisUsable = !isStatic && !m.name.equals("<init>");
            AbstractInsnNode[] insns = m.instructions.toArray();
            boolean changed = false;
            for (int i = 0; i < insns.length; i++) {
                if (!isTarget(insns[i]) || frames[i] == null) continue;
                MethodInsnNode c = (MethodInsnNode) insns[i];
                Frame<BasicValue> f = frames[i];
                int levelSlot = -1;
                List<Integer> objects = new ArrayList<>();
                for (int s = 0; s < f.getLocals(); s++) {
                    String t = objectType(f.getLocal(s));
                    if (t == null || (s == 0 && !thisUsable && !isStatic)) continue;
                    if (s == 0 && !isStatic) {
                        objects.add(0); // this: searched last among the candidates below unless it is itself level-like
                        if (LEVEL_LIKE.contains(t)) {
                            levelSlot = 0;
                            break;
                        }
                        continue;
                    }
                    if (LEVEL_LIKE.contains(t)) {
                        levelSlot = s;
                        break;
                    }
                    if (!t.startsWith("java/") && !t.startsWith("net/minecraft/core/")) objects.add(s);
                }
                InsnList load = new InsnList();
                if (levelSlot >= 0) {
                    load.add(new VarInsnNode(Opcodes.ALOAD, levelSlot));
                } else if (levelField != null && thisUsable && objectType(f.getLocal(0)) != null) {
                    load.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    load.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, levelField, levelFieldDesc));
                } else if (!objects.isEmpty()) {
                    // the helper searches the array (Misc1165.heightOf): this first, then the object locals in slot order
                    load.add(new IntInsnNode(Opcodes.SIPUSH, objects.size()));
                    load.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
                    for (int k = 0; k < objects.size(); k++) {
                        load.add(new InsnNode(Opcodes.DUP));
                        load.add(new IntInsnNode(Opcodes.SIPUSH, k));
                        load.add(new VarInsnNode(Opcodes.ALOAD, objects.get(k)));
                        load.add(new InsnNode(Opcodes.AASTORE));
                    }
                } else {
                    continue; // the level-less row: the overworld's height
                }
                m.instructions.insertBefore(c, load);
                c.owner = HELPER;
                c.desc = c.desc.replace(")Z", "Ljava/lang/Object;)Z");
                c.itf = false;
                changed = true;
                n++;
            }
            if (changed) m.maxStack += 5;
        }
        return n;
    }
}
