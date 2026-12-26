package legacyconnector.v1_7_10.codechicken.lib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.common.collect.HashMultimap;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_6_4.codechicken.lib.asm.ASMHelper$MethodAltercator;
import legacyconnector.v1_6_4.codechicken.lib.asm.InstructionComparator;
import legacyconnector.v1_7_10.codechicken.lib.asm.ASMBlock;
import legacyconnector.v1_7_10.codechicken.lib.asm.ASMHelper;
import legacyconnector.v1_7_10.codechicken.lib.asm.ASMReader;
import legacyconnector.v1_7_10.codechicken.lib.asm.ModularASMTransformer;
import legacyconnector.v1_7_10.codechicken.lib.asm.ObfMapping;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The transformers coremods build with CodeChickenLib: blocks read from .asm files, put into or in place of code of a class. */
class AsmTransformers1710Test {
    @TempDir
    static Path gameDir;

    @BeforeAll
    static void gameFolder() {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
        ASMHelper.config.getTag("dump_asm").setBooleanValue(false); // else the edited classes are printed into the working folder
    }

    private static final ObfMapping ANSWER = new ObfMapping("some/mod/Host", "answer", "()I");

    /** {@code static int answer() { return 1; }} */
    private static byte[] host() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "some/mod/Host", null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "answer", "()I", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.ICONST_1);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Object answer(byte[] bytes) throws Exception {
        Class<?> type = new ClassLoader(AsmTransformers1710Test.class.getClassLoader()) {
            Class<?> define() {
                return defineClass("some.mod.Host", bytes, 0, bytes.length);
            }
        }.define();
        return type.getMethod("answer").invoke(null);
    }

    private static Map<String, ASMBlock> read(String text) {
        return ASMReader.loadResource(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), "test.asm");
    }

    @Test
    void aBlockIsPutBeforeItsNeedle() throws Exception {
        Map<String, ASMBlock> blocks = read("list needle\nIRETURN\n\nlist more\nBIPUSH 41\nIADD\n");
        ModularASMTransformer transformer = new ModularASMTransformer();
        transformer.add(new ModularASMTransformer.MethodInjector(ANSWER, blocks.get("needle"), blocks.get("more"), true));
        assertEquals(42, answer(transformer.transform("some.mod.Host", host())));
    }

    @Test
    void aBlockTakesThePlaceOfItsNeedle() throws Exception {
        Map<String, ASMBlock> blocks = read("list needle\nICONST_1\n\nlist other\nLDC 1000\n");
        ModularASMTransformer transformer = new ModularASMTransformer();
        transformer.add(new ModularASMTransformer.MethodReplacer(ANSWER, blocks.get("needle"), blocks.get("other")));
        assertEquals(1000, answer(transformer.transform("some.mod.Host", host())));
    }

    @Test
    void aClassNoTransformerNamesIsLeftAlone() {
        byte[] bytes = host();
        assertEquals(bytes, new ModularASMTransformer().transform("some.mod.Host", bytes));
    }

    /** The 1.6.4 form: an altercator edits the method; a method the class does not have is an error. */
    @Test
    void theOldAltercators() throws Exception {
        HashMultimap<String, ASMHelper$MethodAltercator> altercators = HashMultimap.create();
        altercators.put("some.mod.Host", new ASMHelper$MethodAltercator(ANSWER) {
            @Override
            public void alter(MethodNode mv) {
                mv.instructions.set(mv.instructions.getFirst(), new InsnNode(Opcodes.ICONST_5));
            }
        });
        assertEquals(5, answer(legacyconnector.v1_6_4.facade.codechicken.lib.asm.ASMHelper.alterMethods("some.mod.Host", host(), altercators)));
        altercators.put("some.mod.Host", new ASMHelper$MethodAltercator(new ObfMapping("some/mod/Host", "absent", "()V")) {
            @Override
            public void alter(MethodNode mv) {
            }
        });
        assertThrows(RuntimeException.class, () -> legacyconnector.v1_6_4.facade.codechicken.lib.asm.ASMHelper.alterMethods("some.mod.Host", host(), altercators));
    }

    @Test
    void theOldSearchAndRemoval() {
        var code = read("list code\nICONST_1\nICONST_2\nIADD\nPOP\nICONST_1\nICONST_2\nIADD\nIRETURN\n").get("code").rawListCopy();
        var needle = read("list needle\nICONST_1\nICONST_2\nIADD\n").get("needle").rawListCopy();
        List<InstructionComparator.InsnListSection> found = InstructionComparator.insnListFindL(code, needle);
        assertEquals(2, found.size());
        legacyconnector.v1_6_4.facade.codechicken.lib.asm.ASMHelper.removeBlock(code, found.get(1));
        assertEquals(1, InstructionComparator.insnListFindL(code, needle).size());
        assertEquals(Opcodes.IRETURN, code.getLast().getOpcode());
    }
}
