package legacyconnector.v1_7_10.codechicken.lib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.asm.ASMHelper;
import legacyconnector.v1_7_10.codechicken.lib.asm.ObfMapping;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** The class file helpers mods build classes with at run time (ForgeMultipart's mixed tile entities). */
class AsmHelperTest {
    @TempDir
    static Path gameDir;

    /** The helper opens the library's config file in the game folder. */
    @BeforeAll
    static void gameFolder() {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
    }

    /** A class of the client only: its supertype and its field's type are in no jar of a dedicated server. */
    private static byte[] clientOnly() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "some/mod/TileClient", null, "absent/client/Base", new String[] {"absent/client/Drawn"});
        w.visitAnnotation("Lcpw/mods/fml/relauncher/SideOnly;", true).visitEnd();
        w.visitField(Opcodes.ACC_PUBLIC, "icon", "Labsent/client/Icon;", null, null).visitEnd();
        var m = w.visitMethod(Opcodes.ACC_PUBLIC, "draw", "(Labsent/client/Icon;)Z", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.ICONST_1);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(1, 2);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void aClientOnlyClassIsReadWithoutLoadingAnything() {
        ClassNode node = ASMHelper.createClassNode(clientOnly());
        assertEquals("some/mod/TileClient", node.name);
        assertEquals("absent/client/Base", node.superName);
        assertEquals(List.of("absent/client/Drawn"), node.interfaces);
        assertNotNull(ASMHelper.findMethod(new ObfMapping("some/mod/TileClient", "draw", "(Labsent/client/Icon;)Z"), node));
        assertThrows(ClassNotFoundException.class, () -> Class.forName("absent.client.Base"));
    }

    @Test
    void whatIsWrittenReadsBackTheSame() {
        ClassNode node = ASMHelper.createClassNode(clientOnly());
        node.name = "some/mod/Mixed";
        ClassNode again = ASMHelper.createClassNode(ASMHelper.createBytes(node, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS));
        assertEquals("some/mod/Mixed", again.name);
        assertEquals(1, again.methods.size());
        assertEquals(1, again.fields.size());
    }
}
