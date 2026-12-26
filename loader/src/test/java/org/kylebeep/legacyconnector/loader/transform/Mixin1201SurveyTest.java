package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** The offline survey reports what the translator does with a jar's hooks: a selector only the jar's refmap can name is no lost hook. */
class Mixin1201SurveyTest {
    @TempDir
    Path dir;

    @Test
    void aSelectorNamedByTheRefmapIsNoLoss() throws Exception {
        String named = survey("named.jar", "\"refmap\":\"m.refmap.json\",");
        assertTrue(named.contains("named.jar: 1 mixins; exact 1, repaired 0, dropped 0, unproven 0"), named);
        String bare = survey("bare.jar", "");
        assertTrue(bare.contains("bare.jar: 1 mixins; exact 0"), bare);
    }

    /** Forge's loading screen is NeoForgeLoadingOverlay in 1.21.1; a class rename the survey only sees by running the translator. */
    @Test
    void aMixinOfForgesLoadingScreenIsKept() throws Exception {
        String s = survey("overlay.jar", "", "net/minecraftforge/client/loading/ForgeLoadingOverlay", "render",
                "(Lnet/minecraft/client/gui/GuiGraphics;IIFLorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V");
        assertTrue(s.contains("overlay.jar: 1 mixins; ") && !s.contains("@CLASS") && !s.contains("@DROP"), s);
    }

    private String survey(String name, String refmap) throws Exception {
        return survey(name, refmap, "net/minecraft/world/entity/Entity", "yarnTick", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V");
    }

    private String survey(String name, String refmap, String target, String selector, String desc) throws Exception {
        Path jar = dir.resolve(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            put(z, "META-INF/mods.toml", "modLoader=\"javafml\"\nloaderVersion=\"[47,)\"\nlicense=\"x\"\n[[mods]]\nmodId=\"surveyed\"\nversion=\"1\"\n"
                    + "[[dependencies.surveyed]]\nmodId=\"minecraft\"\nmandatory=true\nversionRange=\"[1.20.1]\"\nordering=\"NONE\"\nside=\"BOTH\"\n");
            put(z, "m.mixins.json", "{\"package\":\"m\"," + refmap + "\"mixins\":[\"TickMixin\"]}");
            // a refmap no config names is read too, so the bare jar ships none
            if (!refmap.isEmpty()) put(z, "m.refmap.json", "{\"mappings\":{\"m/TickMixin\":{\"yarnTick\":\"Lnet/minecraft/world/entity/Entity;m_8119_()V\"}}}");
            z.putNextEntry(new ZipEntry("m/TickMixin.class"));
            z.write(mixin(target, selector, desc));
        }
        Path report = dir.resolve(name + ".txt");
        Mixin1201Survey.main(new String[] {report.toString(), jar.toString()});
        return Files.readString(report);
    }

    private static void put(ZipOutputStream z, String name, String text) throws Exception {
        z.putNextEntry(new ZipEntry(name));
        z.write(text.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] mixin(String target, String selector, String desc) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "m/TickMixin", null, "java/lang/Object", null);
        AnnotationVisitor a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        array(a, "value", List.of(Type.getObjectType(target)));
        a.visitEnd();
        MethodVisitor h = w.visitMethod(Opcodes.ACC_PRIVATE, "onTick", desc, null, null);
        AnnotationVisitor inject = h.visitAnnotation("Lorg/spongepowered/asm/mixin/injection/Inject;", true);
        array(inject, "method", List.of(selector));
        AnnotationVisitor ats = inject.visitArray("at");
        AnnotationVisitor at = ats.visitAnnotation(null, "Lorg/spongepowered/asm/mixin/injection/At;");
        at.visit("value", "HEAD");
        at.visitEnd();
        ats.visitEnd();
        inject.visitEnd();
        h.visitCode();
        h.visitInsn(Opcodes.RETURN);
        h.visitMaxs(0, 8);
        h.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static void array(AnnotationVisitor a, String name, List<?> values) {
        AnnotationVisitor v = a.visitArray(name);
        for (Object o : values) v.visit(null, o);
        v.visitEnd();
    }
}
