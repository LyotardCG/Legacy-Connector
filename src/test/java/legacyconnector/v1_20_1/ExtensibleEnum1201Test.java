package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.transform.ExtensibleEnumCreate1201;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's own Forge {@code IExtensibleEnum}: its {@code create(name, args...)} placeholder (throws "Enum not extended") gets the body
 * Forge's enum extender gave it, so another mod's {@code create} call adds a constant that {@code values()}, {@code valueOf} and
 * {@code EnumSet} see, also after the JDK cached the constants.
 */
class ExtensibleEnum1201Test implements Opcodes {
    private static final String NAME = "test/ext/Kind";
    private static final String SELF = "L" + NAME + ";";

    @Test
    void createAddsAConstantEveryLookupSees() throws Exception {
        Class<?> kind = define(true);
        Object a = kind.getMethod("valueOf", String.class).invoke(null, "A");
        assertEquals(1, kind.getEnumConstants().length); // fills the JDK's caches before the constant is added
        Method create = kind.getMethod("create", String.class, int.class, String.class);
        Object b = create.invoke(null, "B", 9, "bee");
        assertEquals("B", ((Enum<?>) b).name());
        assertEquals(1, ((Enum<?>) b).ordinal());
        assertEquals(9, kind.getMethod("power").invoke(b));
        assertEquals("bee", kind.getMethod("label").invoke(b));
        Object[] values = (Object[]) kind.getMethod("values").invoke(null);
        assertEquals(2, values.length);
        assertSame(a, values[0]);
        assertSame(b, values[1]);
        assertSame(b, kind.getMethod("valueOf", String.class).invoke(null, "B"));
        assertEquals(2, kind.getEnumConstants().length);
        assertEquals(2, enumSetSize(kind));
        assertSame(b, create.invoke(null, "B", 9, "bee"), "the same name gives the same constant");
        assertTrue(!Modifier.isFinal(kind.getDeclaredField("$VALUES").getModifiers()), "$VALUES is written after class init");
    }

    @Test
    void untouchedPlaceholderStillThrows() throws Exception {
        Class<?> kind = define(false);
        InvocationTargetException e = assertThrows(InvocationTargetException.class,
                () -> kind.getMethod("create", String.class, int.class, String.class).invoke(null, "B", 9, "bee"));
        assertEquals("Enum not extended", e.getCause().getMessage());
    }

    @Test
    void createWithoutAMatchingConstructorIsLeftAlone() {
        ClassNode n = enumNode();
        MethodNode odd = placeholder("(Ljava/lang/String;J)" + SELF);
        n.methods.add(odd);
        assertEquals(1, ExtensibleEnumCreate1201.apply(n), "only the create(String, int, String) has a constructor to call");
        assertEquals(ATHROW, odd.instructions.getLast().getOpcode());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int enumSetSize(Class<?> kind) {
        return EnumSet.allOf((Class) kind).size();
    }

    private static Class<?> define(boolean translate) {
        ClassNode n = enumNode();
        if (translate) assertEquals(1, ExtensibleEnumCreate1201.apply(n));
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        byte[] bytes = w.toByteArray();
        return new ClassLoader(ExtensibleEnum1201Test.class.getClassLoader()) {
            Class<?> load() {
                return defineClass(NAME.replace('/', '.'), bytes, 0, bytes.length);
            }
        }.load();
    }

    /** {@code enum Kind implements IExtensibleEnum { A(7, "a"); final int power; final String label; static Kind create(String, int, String) {throw} }} */
    private static ClassNode enumNode() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_FINAL | ACC_SUPER | ACC_ENUM;
        n.name = NAME;
        n.superName = "java/lang/Enum";
        n.interfaces.add("legacyconnector/v1_20_1/net/minecraftforge/common/IExtensibleEnum");
        n.fields.add(new FieldNode(ACC_PUBLIC | ACC_STATIC | ACC_FINAL | ACC_ENUM, "A", SELF, null, null));
        n.fields.add(new FieldNode(ACC_PRIVATE | ACC_STATIC | ACC_FINAL | ACC_SYNTHETIC, "$VALUES", "[" + SELF, null, null));
        n.fields.add(new FieldNode(ACC_PRIVATE | ACC_FINAL, "power", "I", null, null));
        n.fields.add(new FieldNode(ACC_PRIVATE | ACC_FINAL, "label", "Ljava/lang/String;", null, null));

        MethodNode init = new MethodNode(ACC_PRIVATE, "<init>", "(Ljava/lang/String;IILjava/lang/String;)V", null, null);
        InsnList c = init.instructions;
        c.add(new VarInsnNode(ALOAD, 0));
        c.add(new VarInsnNode(ALOAD, 1));
        c.add(new VarInsnNode(ILOAD, 2));
        c.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/Enum", "<init>", "(Ljava/lang/String;I)V", false));
        c.add(new VarInsnNode(ALOAD, 0));
        c.add(new VarInsnNode(ILOAD, 3));
        c.add(new FieldInsnNode(PUTFIELD, NAME, "power", "I"));
        c.add(new VarInsnNode(ALOAD, 0));
        c.add(new VarInsnNode(ALOAD, 4));
        c.add(new FieldInsnNode(PUTFIELD, NAME, "label", "Ljava/lang/String;"));
        c.add(new InsnNode(RETURN));
        n.methods.add(init);

        MethodNode clinit = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        c = clinit.instructions;
        c.add(new TypeInsnNode(NEW, NAME));
        c.add(new InsnNode(DUP));
        c.add(new LdcInsnNode("A"));
        c.add(new InsnNode(ICONST_0));
        c.add(new LdcInsnNode(7));
        c.add(new LdcInsnNode("a"));
        c.add(new MethodInsnNode(INVOKESPECIAL, NAME, "<init>", init.desc, false));
        c.add(new FieldInsnNode(PUTSTATIC, NAME, "A", SELF));
        c.add(new InsnNode(ICONST_1));
        c.add(new TypeInsnNode(ANEWARRAY, NAME));
        c.add(new InsnNode(DUP));
        c.add(new InsnNode(ICONST_0));
        c.add(new FieldInsnNode(GETSTATIC, NAME, "A", SELF));
        c.add(new InsnNode(AASTORE));
        c.add(new FieldInsnNode(PUTSTATIC, NAME, "$VALUES", "[" + SELF));
        c.add(new InsnNode(RETURN));
        n.methods.add(clinit);

        MethodNode values = new MethodNode(ACC_PUBLIC | ACC_STATIC, "values", "()[" + SELF, null, null);
        c = values.instructions;
        c.add(new FieldInsnNode(GETSTATIC, NAME, "$VALUES", "[" + SELF));
        c.add(new MethodInsnNode(INVOKEVIRTUAL, "[" + SELF, "clone", "()Ljava/lang/Object;", false));
        c.add(new TypeInsnNode(CHECKCAST, "[" + SELF));
        c.add(new InsnNode(ARETURN));
        n.methods.add(values);

        MethodNode valueOf = new MethodNode(ACC_PUBLIC | ACC_STATIC, "valueOf", "(Ljava/lang/String;)" + SELF, null, null);
        c = valueOf.instructions;
        c.add(new LdcInsnNode(Type.getObjectType(NAME)));
        c.add(new VarInsnNode(ALOAD, 0));
        c.add(new MethodInsnNode(INVOKESTATIC, "java/lang/Enum", "valueOf", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;", false));
        c.add(new TypeInsnNode(CHECKCAST, NAME));
        c.add(new InsnNode(ARETURN));
        n.methods.add(valueOf);

        n.methods.add(getter("power", "I", IRETURN));
        n.methods.add(getter("label", "Ljava/lang/String;", ARETURN));
        n.methods.add(placeholder("(Ljava/lang/String;ILjava/lang/String;)" + SELF));
        return n;
    }

    private static MethodNode getter(String field, String desc, int ret) {
        MethodNode m = new MethodNode(ACC_PUBLIC, field, "()" + desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, NAME, field, desc));
        m.instructions.add(new InsnNode(ret));
        return m;
    }

    /** The body Forge 1.20.1 mods compile into {@code create}: {@code throw new IllegalStateException("Enum not extended");}. */
    private static MethodNode placeholder(String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "create", desc, null, null);
        m.instructions.add(new TypeInsnNode(NEW, "java/lang/IllegalStateException"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new LdcInsnNode("Enum not extended"));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/IllegalStateException", "<init>", "(Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(ATHROW));
        return m;
    }
}
