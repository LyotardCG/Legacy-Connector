package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.19.2 item decorator written as a lambda: Forge 43's {@code render(font, stack, x, y, blitOffset)}. Its class is made at run time, so the class
 * bridge cannot reach it, and drawing a decorated item threw AbstractMethodError for 1.21.1's {@code render(graphics, font, stack, x, y)}.
 */
class ItemDecoratorLambda1192Test implements Opcodes {
    private static final String DECORATOR = "net/neoforged/neoforge/client/IItemDecorator";
    private static final String OLD = "(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IIF)Z";
    private static final String NEW = "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)Z";
    private static final String GAPS = "org/kylepitcock/legacyconnector/v1_19_2/migrate/ClientGaps1192";

    @Test
    void aDecoratorLambdaGetsAnAdapterWithTheNewMethod() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Decorators";
        n.superName = "java/lang/Object";
        MethodNode body = new MethodNode(ACC_PRIVATE | ACC_STATIC, "lambda$register$0", OLD, null, null);
        body.instructions.add(new InsnNode(ICONST_0));
        body.instructions.add(new InsnNode(IRETURN));
        n.methods.add(body);
        MethodNode make = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", "()L" + DECORATOR + ";", null, null);
        Handle bootstrap = new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        InvokeDynamicInsnNode indy = new InvokeDynamicInsnNode("render", "()L" + DECORATOR + ";", bootstrap, Type.getMethodType(OLD),
                new Handle(H_INVOKESTATIC, n.name, body.name, OLD, false), Type.getMethodType(OLD));
        make.instructions.add(indy);
        make.instructions.add(new InsnNode(ARETURN));
        n.methods.add(make);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);

        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));

        assertEquals(Type.getMethodType(NEW), indy.bsmArgs[0], "the lambda implements 1.21.1's render");
        Handle adapter = (Handle) indy.bsmArgs[1];
        MethodNode generated = n.methods.stream().filter(m -> m.name.equals(adapter.getName()) && m.desc.equals(adapter.getDesc())).findFirst().orElse(null);
        assertNotNull(generated, "the adapter is a method of the class");
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : generated.instructions) if (in instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name);
        assertEquals(List.of(GAPS + ".beginLambdaDecoration", n.name + "." + body.name, GAPS + ".endLambdaDecoration"), calls,
                "the pose is applied, the mod's body runs with the old parameters, the pose is restored");
        assertTrue(generated.desc.startsWith("(Lnet/minecraft/client/gui/GuiGraphics;"));
    }
}
