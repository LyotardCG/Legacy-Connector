package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.signature.SignatureReader;
import org.objectweb.asm.signature.SignatureVisitor;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge 1.20.1 delivered a {@code GenericEvent} only to the handlers declared for its generic type ({@code @SubscribeEvent void on(SomeEvent<Foo> e)} ran
 * for events whose {@code getGenericType()} is {@code Foo}). NeoForge 1.21.1's bus has no generic events, so such a handler would get every event of the
 * class. An annotated handler whose event parameter is declared with a class as type argument gets a guard at its head: it returns at once when the event
 * is a generic event of another type ({@code ForgeApi1201.genericMismatch}, which compares class names, so the type argument's class is never loaded and
 * any other event passes). {@code AttachCapabilitiesEvent} keeps its own guard ({@link AttachGuards1201}); a wildcard or type variable argument (no filter
 * on Forge for {@code <?>}) gets none.
 */
final class GenericEventGuards1201 {
    static final String SUBSCRIBE = "Lnet/neoforged/bus/api/SubscribeEvent;";
    static final String HELPER = "legacyconnector/v1_20_1/ForgeApi1201";

    private GenericEventGuards1201() {}

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.name.startsWith("<") || m.signature == null || m.instructions == null || m.instructions.size() == 0 || !m.desc.endsWith(")V")) continue;
            if (m.visibleAnnotations == null || m.visibleAnnotations.stream().map(a -> a.desc).noneMatch(SUBSCRIBE::equals)) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            if (args.length != 1 || args[0].getSort() != Type.OBJECT) continue;
            String event = args[0].getInternalName();
            if (event.equals(AttachGuards1201.EVENT) || event.startsWith("net/neoforged/") || event.startsWith("java/")) continue;
            String target = firstTypeArgument(m.signature);
            if (target == null) continue;
            int slot = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
            InsnList guard = new InsnList();
            LabelNode go = new LabelNode();
            guard.add(new VarInsnNode(Opcodes.ALOAD, slot));
            guard.add(new LdcInsnNode(target.replace('/', '.')));
            guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "genericMismatch", "(Ljava/lang/Object;Ljava/lang/String;)Z", false));
            guard.add(new JumpInsnNode(Opcodes.IFEQ, go));
            guard.add(new InsnNode(Opcodes.RETURN));
            guard.add(go);
            m.instructions.insert(guard);
            n++;
        }
        return n;
    }

    /** The class named by the (exact, not wildcard) type argument of the first parameter of a method signature, or null. */
    static String firstTypeArgument(String signature) {
        String[] found = new String[1];
        int[] param = {-1};
        try {
            new SignatureReader(signature).accept(new SignatureVisitor(Opcodes.ASM9) {
                @Override
                public SignatureVisitor visitParameterType() {
                    param[0]++;
                    final int mine = param[0];
                    return new SignatureVisitor(Opcodes.ASM9) {
                        int depth;

                        @Override
                        public void visitClassType(String name) {
                        }

                        @Override
                        public SignatureVisitor visitTypeArgument(char wildcard) {
                            if (mine != 0 || wildcard != '=' || depth++ > 0) return new SignatureVisitor(Opcodes.ASM9) {};
                            return new SignatureVisitor(Opcodes.ASM9) {
                                @Override
                                public void visitClassType(String name) {
                                    if (found[0] == null) found[0] = name;
                                }

                                @Override
                                public SignatureVisitor visitTypeArgument(char w) {
                                    return new SignatureVisitor(Opcodes.ASM9) {};
                                }
                            };
                        }
                    };
                }
            });
        } catch (RuntimeException e) {
            return null;
        }
        return found[0];
    }
}
