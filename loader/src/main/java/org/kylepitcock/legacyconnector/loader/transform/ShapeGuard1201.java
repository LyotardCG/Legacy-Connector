package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A translated block's shape methods asked without a real level. Code outside the block (a culling cache built for every state when the renderer loads,
 * say) asks {@code getOcclusionShape} and the other shape methods with an empty {@code BlockGetter}; a block whose shape reads its own block entity there
 * (a block that mimics another) throws, and the exception fails a whole resource reload. The legacy override of each shape method keeps its body under a
 * private name; the method itself calls that body and hands an exception to {@code ShapeGuard1201.fallback}, which rethrows it unless the getter has no
 * real level (an empty getter, or no block entity at the position of a block that has one), and then answers the default an unloaded block gives. Only
 * the translated jar's own classes pass through here: native blocks are never wrapped.
 */
public final class ShapeGuard1201 {
    private ShapeGuard1201() {}

    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String GETTER = "Lnet/minecraft/world/level/BlockGetter;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String SHAPE = "Lnet/minecraft/world/phys/shapes/VoxelShape;";
    private static final String CONTEXT_DESC = "(" + STATE + GETTER + POS + "Lnet/minecraft/world/phys/shapes/CollisionContext;)" + SHAPE;
    private static final String PLAIN_DESC = "(" + STATE + GETTER + POS + ")" + SHAPE;
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/ShapeGuard1201";
    static final String HELPER_DESC = "(Ljava/lang/Throwable;Ljava/lang/Object;" + STATE + GETTER + POS + "Ljava/lang/String;)" + SHAPE;
    /** Prefix of the private method that keeps the mod's body. */
    static final String BODY_PREFIX = "legacyconnector$shape$";

    /** The shape methods of 1.21.1's BlockBehaviour a block overrides, by name and descriptor. */
    static boolean isShapeMethod(String name, String desc) {
        return switch (name) {
            case "getShape", "getCollisionShape", "getVisualShape" -> desc.equals(CONTEXT_DESC);
            case "getOcclusionShape", "getBlockSupportShape", "getInteractionShape" -> desc.equals(PLAIN_DESC);
            default -> false;
        };
    }

    /** Wraps the shape methods of the jar's classes (bytes replaced in place); returns the classes changed. */
    public static List<String> apply(Map<String, byte[]> classes) {
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, byte[]> e : classes.entrySet()) {
            if (!e.getKey().endsWith(".class")) continue;
            byte[] bytes = e.getValue();
            if (!mentionsShape(bytes)) continue;
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            if ((node.access & Opcodes.ACC_INTERFACE) != 0) continue;
            List<MethodNode> added = new ArrayList<>();
            for (MethodNode m : node.methods) {
                if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) continue;
                if (!isShapeMethod(m.name, m.desc) || m.instructions == null || m.instructions.size() == 0) continue;
                added.add(wrap(node, m));
            }
            if (added.isEmpty()) continue;
            node.methods.addAll(added);
            ClassWriter w = new ClassWriter(0);   // the body keeps its own frames; the wrapper brings its one frame
            node.accept(w);
            e.setValue(w.toByteArray());
            changed.add(node.name);
        }
        return changed;
    }

    private static boolean mentionsShape(byte[] bytes) {
        String text = new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
        return text.contains("net/minecraft/world/phys/shapes/VoxelShape") && text.contains("Shape");
    }

    /**
     * Moves the method's body into a private method and makes the method a guarded call of it. Returns the new private method; {@code m} becomes the
     * wrapper.
     */
    private static MethodNode wrap(ClassNode owner, MethodNode m) {
        MethodNode body = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC, BODY_PREFIX + m.name, m.desc, m.signature,
                m.exceptions == null ? null : m.exceptions.toArray(new String[0]));
        body.instructions = m.instructions;
        body.tryCatchBlocks = m.tryCatchBlocks;
        body.localVariables = m.localVariables;
        body.maxLocals = m.maxLocals;
        body.maxStack = m.maxStack;

        Type[] args = Type.getArgumentTypes(m.desc);
        InsnList in = new InsnList();
        LabelNode start = new LabelNode(), end = new LabelNode(), handler = new LabelNode();
        in.add(start);
        in.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (Type a : args) {
            in.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot));
            slot += a.getSize();
        }
        in.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner.name, body.name, m.desc, false));
        in.add(end);
        in.add(new InsnNode(Opcodes.ARETURN));
        in.add(handler);
        Object[] locals = new Object[args.length + 1];
        locals[0] = owner.name;
        for (int i = 0; i < args.length; i++) locals[i + 1] = args[i].getInternalName();
        in.add(new FrameNode(Opcodes.F_FULL, locals.length, locals, 1, new Object[] {"java/lang/Throwable"}));
        int thrown = slot;
        in.add(new VarInsnNode(Opcodes.ASTORE, thrown));
        in.add(new VarInsnNode(Opcodes.ALOAD, thrown));
        in.add(new VarInsnNode(Opcodes.ALOAD, 0));
        in.add(new VarInsnNode(Opcodes.ALOAD, 1));   // state
        in.add(new VarInsnNode(Opcodes.ALOAD, 2));   // getter
        in.add(new VarInsnNode(Opcodes.ALOAD, 3));   // pos
        in.add(new LdcInsnNode(m.name));
        in.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "fallback", HELPER_DESC, false));
        in.add(new InsnNode(Opcodes.ARETURN));

        m.instructions = in;
        m.tryCatchBlocks = new ArrayList<>(List.of(new TryCatchBlockNode(start, end, handler, "java/lang/RuntimeException")));
        m.localVariables = null;
        m.maxLocals = thrown + 1;
        m.maxStack = Math.max(slot, 6);
        return body;
    }
}
