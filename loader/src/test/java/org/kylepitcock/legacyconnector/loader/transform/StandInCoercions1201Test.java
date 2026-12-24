package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/**
 * The client gaps the ATM 7 client run found in code that 1.18.2 compiled against Forge classes which were subclasses of the game's: the
 * ForgeModelBakery stand-in passed on as a ModelBakery (Immersive Engineering, Mekanism, Patchouli, Farmer's Delight), a mixin handler casting the
 * game's model location record to the legacy class (Placebo), a subclass of 1.18.2's ModelDataMap (FramedBlocks).
 */
class StandInCoercions1201Test {
    private static final String FMB = StandInCoercions1201.FMB;
    private static final String BAKERY = StandInCoercions1201.BAKERY;

    private static ClassNode cls(String name) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = "java/lang/Object";
        return node;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext())
            if (i instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name);
        return out;
    }

    @Test
    void aStandInBakeryBelowTheTopOfTheStackIsPassedOnAsTheGamesBakery() throws Exception {
        // static void setup(ForgeModelBakery loader, int n) { Models.load(loader, n); }  with load(ModelBakery, int)
        ClassNode c = cls("x/Setup");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "setup", "(L" + FMB + ";I)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "x/Models", "load", "(L" + BAKERY + ";I)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        c.methods.add(m);

        assertEquals(1, StandInCoercions1201.apply(c, StandInCoercions1201.coercions(new Mc1201Hierarchy(), false)));
        assertEquals(List.of("ForgeModelBakery.toBakery", "Models.load"), calls(m));
        assertEquals(4, m.maxLocals, "the int and the bakery went through two fresh locals");
        new Analyzer<>(new BasicVerifier()).analyze(c.name, m); // the stack still adds up
    }

    @Test
    void aStandInOnTopOfTheStackIsConvertedInPlaceAndOtherValuesAreLeftAlone() {
        ClassNode c = cls("x/Hold");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "keep", "(L" + FMB + ";L" + BAKERY + ";)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "x/Models", "keep", "(L" + BAKERY + ";)V", false));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1)); // already the game's bakery
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "x/Models", "keep", "(L" + BAKERY + ";)V", false));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // a call that takes the stand-in itself
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "x/Models", "own", "(L" + FMB + ";)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 1;
        m.maxLocals = 2;
        c.methods.add(m);

        assertEquals(1, StandInCoercions1201.apply(c, StandInCoercions1201.coercions(new Mc1201Hierarchy(), false)));
        assertEquals(List.of("ForgeModelBakery.toBakery", "Models.keep", "Models.keep", "Models.own"), calls(m));
        assertEquals(2, m.maxLocals);
    }

    @Test
    void aCastOfTheGamesBakeryToTheStandInWrapsIt() {
        ClassNode c = cls("x/Cast");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "cast", "(L" + BAKERY + ";)L" + FMB + ";", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, FMB));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(m);

        assertEquals(1, StandInCoercions1201.apply(c, StandInCoercions1201.coercions(new Mc1201Hierarchy(), false)));
        assertEquals(List.of("ForgeModelBakery.fromBakery"), calls(m));
    }

    @Test
    void aMixinHandlerOfAModelLocationReadsTheLegacyClassAndHandsBackTheRecord() {
        String cir = CallbackReturns1201.CIR;
        ClassNode c = cls("x/ShaperMixin");
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "stateToModelLocation", "(L" + cir + ";)V",
                "(L" + cir + "<L" + CallbackReturns1201.MIG + "LegacyModelResourceLocation" + ";>;)V", null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "getReturnValue", "()Ljava/lang/Object;", false));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, CallbackReturns1201.MIG + "LegacyModelResourceLocation"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "setReturnValue", "(Ljava/lang/Object;)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
        // a handler of another return type is left alone
        MethodNode other = new MethodNode(Opcodes.ACC_PRIVATE, "other", "(L" + cir + ";)V", "(L" + cir + "<Ljava/lang/String;>;)V", null);
        other.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        other.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "getReturnValue", "()Ljava/lang/Object;", false));
        other.instructions.add(new InsnNode(Opcodes.POP));
        other.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(other);

        assertEquals(2, CallbackReturns1201.apply(c));
        assertEquals(List.of("CallbackInfoReturnable.getReturnValue", "ModelLocationCompat.fromReturnValue", "ModelLocationCompat.toReturnValue",
                "CallbackInfoReturnable.setReturnValue"), calls(m));
        assertEquals(List.of("CallbackInfoReturnable.getReturnValue"), calls(other));
    }

    @Test
    void aHandlerOfTheBakeryOrOfModelDataHandsTheGameItsOwnClass() {
        String cir = CallbackReturns1201.CIR;
        ClassNode c = cls("x/BakeryMixin");
        for (String t : List.of(BAKERY, ModelData1182Pass.MODEL_DATA)) {
            MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "h" + t.length(), "(L" + cir + ";)V", "(L" + cir + "<L" + t + ";>;)V", null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "getReturnValue", "()Ljava/lang/Object;", false));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "setReturnValue", "(Ljava/lang/Object;)V", false));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            c.methods.add(m);
        }
        assertEquals(2, CallbackReturns1201.apply(c));
        assertEquals(List.of("CallbackInfoReturnable.getReturnValue", "ForgeModelBakery.toBakery", "CallbackInfoReturnable.setReturnValue"), calls(c.methods.get(0)));
        assertEquals(List.of("CallbackInfoReturnable.getReturnValue", "ModelDataBox1182.box", "CallbackInfoReturnable.setReturnValue"), calls(c.methods.get(1)));
    }

    @Test
    void aSubclassOfTheOldModelDataMapGetsTheMapStandInAsItsSuperClass() {
        String md = ModelData1182Pass.MODEL_DATA;
        ClassNode c = cls("x/FramedData");
        c.superName = md;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, md, "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(init);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);

        assertTrue(ModelData1182Pass.apply(c, h) > 0);
        assertEquals(ModelData1182Pass.MAP, c.superName);
        assertEquals(ModelData1182Pass.MAP, ((MethodInsnNode) init.instructions.get(1)).owner);
    }
}
