package org.kylebeep.legacyconnector.loader.tools;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Release build step (Forge 1.20.1): the runtime looks up Minecraft members by their Mojang names (getDeclaredField("soundEngine")),
 * which a released game lacks (SRG names). Redirects Class/Lookup member lookups of the runtime jar to its {@code SrgReflect}, and writes
 * the Mojang-to-SRG member table SrgReflect reads (from the build's namedToIntermediate.tsrg).
 * <p>Usage: {@code SrgReflectRewriter <in.jar> <out.jar> <namedToIntermediate.tsrg>}
 */
public final class SrgReflectRewriter {
    static final String HELPER = "org/kylebeep/legacyconnector/forge/SrgReflect";
    static final String TABLE = "legacyconnector/srg-members.txt";
    private static final String CLASS = "java/lang/Class";
    private static final String LOOKUP = "java/lang/invoke/MethodHandles$Lookup";
    private static final Set<String> CLASS_METHODS = Set.of("getDeclaredField", "getField", "getDeclaredMethod", "getMethod");
    private static final Set<String> LOOKUP_METHODS = Set.of("findVirtual", "findStatic", "findSpecial", "findGetter", "findSetter",
            "findStaticGetter", "findStaticSetter", "findVarHandle", "findStaticVarHandle");

    private SrgReflectRewriter() {}

    public static void main(String[] args) throws IOException {
        Path in = Path.of(args[0]), out = Path.of(args[1]), tsrg = Path.of(args[2]);
        int[] redirected = {0};
        Files.createDirectories(out.toAbsolutePath().getParent());
        try (ZipFile zip = new ZipFile(in.toFile()); ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(out))) {
            for (var it = zip.entries(); it.hasMoreElements(); ) {
                ZipEntry e = it.nextElement();
                if (e.getName().equals(TABLE)) continue;
                zos.putNextEntry(new ZipEntry(e.getName()));
                if (!e.isDirectory()) {
                    byte[] data = zip.getInputStream(e).readAllBytes();
                    if (e.getName().endsWith(".class") && !e.getName().equals(HELPER + ".class")) data = rewrite(data, redirected);
                    zos.write(data);
                }
                zos.closeEntry();
            }
            zos.putNextEntry(new ZipEntry(TABLE));
            int members = writeTable(tsrg, zos);
            zos.closeEntry();
            System.out.println("SrgReflectRewriter: " + redirected[0] + " lookup call(s) redirected, " + members + " member name(s) in the table");
        }
    }

    static byte[] rewrite(byte[] data, int[] count) {
        ClassReader reader = new ClassReader(data);
        ClassWriter writer = new ClassWriter(reader, 0);
        boolean[] changed = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exc) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, sig, exc)) {
                    @Override
                    public void visitMethodInsn(int op, String owner, String mName, String mDesc, boolean itf) {
                        if (op == Opcodes.INVOKEVIRTUAL && (owner.equals(CLASS) && CLASS_METHODS.contains(mName)
                                || owner.equals(LOOKUP) && LOOKUP_METHODS.contains(mName))) {
                            // the receiver becomes the first argument: same stack shape, no frame change
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HELPER, mName, "(L" + owner + ";" + mDesc.substring(1), false);
                            count[0]++;
                            changed[0] = true;
                            return;
                        }
                        super.visitMethodInsn(op, owner, mName, mDesc, itf);
                    }
                };
            }
        }, 0);
        return changed[0] ? writer.toByteArray() : data;
    }

    /** Lines "owner name srg" (fields) and "owner name(params) srg" (methods), only members whose name changes. */
    static int writeTable(Path tsrg, OutputStream out) throws IOException {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        String owner = null;
        List<String> lines = Files.readAllLines(tsrg, StandardCharsets.UTF_8);
        for (String line : lines) {
            if (line.isEmpty() || line.startsWith("tsrg")) continue;
            if (!line.startsWith("\t")) {
                owner = line.split(" ")[0];
                continue;
            }
            if (line.startsWith("\t\t") || owner == null) continue; // parameter or static markers
            String[] p = line.trim().split(" ");
            if (p.length == 2 && !p[0].equals(p[1])) {
                sb.append(owner).append(' ').append(p[0]).append(' ').append(p[1]).append('\n');
                n++;
            } else if (p.length == 3 && !p[0].equals(p[2])) {
                sb.append(owner).append(' ').append(p[0]).append(p[1], 0, p[1].indexOf(')') + 1).append(' ').append(p[2]).append('\n');
                n++;
            }
        }
        out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        return n;
    }
}
