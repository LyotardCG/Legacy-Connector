package org.kylepitcock.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A coremod jar without {@code @Mod} whose loading plugin names a mod container ({@code IFMLLoadingPlugin.getModContainerClass}) that extends
 * {@code DummyModContainer} and stores a constant into {@code ModMetadata.modId}: FML 1.7.10 listed that container as a mod (Player API's
 * {@code PlayerAPIContainer}, id {@code PlayerAPI}), so other mods require it and its jar was a mod. The jar's {@link LegacyJar#containerMod}
 * makes the translated jar a mod file with an entrypoint that does nothing (the plugin constructs and registers its container itself, as FML
 * did), so the mixins generated for what its coremod adds to Minecraft's classes ({@code CoremodAdditionMixins}) are registered. Only the
 * static form is taken (the class the plugin names by a constant, the id a constant); any other jar stays a game library as before.
 */
public final class CoreModContainers {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    private CoreModContainers() {}

    /** The container's metadata as the static read finds it: the id is never null. */
    public record Container(String containerClass, String modId, String name, String version, String versionField) {
        public Container(String containerClass, String modId, String name, String version) {
            this(containerClass, modId, name, version, null);
        }
    }

    /** Sets {@link LegacyJar#containerMod} of a jar without {@code @Mod}, from its plugin and container classes in {@code zip}. */
    static void read(ZipFile zip, LegacyJar jar) {
        try {
            byte[] plugin = bytes(zip, jar.coreModClass.trim().replace('.', '/') + ".class");
            String containerClass = plugin == null ? null : containerClass(plugin);
            byte[] container = containerClass == null ? null : bytes(zip, containerClass + ".class");
            Container c = container == null ? null : container(container);
            if (c == null) return;
            String version = c.version();
            if (version == null && c.versionField() != null) {
                // the version a static field of the jar holds (Player API: PlayerAPIPlugin.Version), set from a constant
                int dot = c.versionField().lastIndexOf('.');
                byte[] owner = bytes(zip, c.versionField().substring(0, dot) + ".class");
                if (owner != null) version = staticConstant(owner, c.versionField().substring(dot + 1));
            }
            LegacyModDecl decl = new LegacyModDecl();
            decl.legacyId = c.modId();
            decl.mainClass = c.containerClass();
            decl.name = c.name() == null || c.name().isBlank() ? c.modId() : c.name();
            decl.version = version == null || version.isBlank() ? "0.0.0-legacy" : version;
            decl.description = "Mod container of the coremod " + jar.coreModClass.trim();
            decl.containerOnly = true;
            jar.containerMod = decl;
            if (!jar.containerModIds.contains(c.modId())) jar.containerModIds.add(c.modId());
        } catch (IOException | RuntimeException e) {
            // best effort: the jar stays a game library
        }
    }

    private static byte[] bytes(ZipFile zip, String name) throws IOException {
        ZipEntry e = zip.getEntry(name);
        if (e == null) return null;
        try (InputStream in = zip.getInputStream(e)) {
            return in.readAllBytes();
        }
    }

    /** The class (internal name) {@code getModContainerClass()} returns as a constant, or null. */
    public static String containerClass(byte[] plugin) {
        String[] found = new String[1];
        new ClassReader(plugin).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                if (!name.equals("getModContainerClass") || !desc.equals("()Ljava/lang/String;")) return null;
                return new MethodVisitor(Opcodes.ASM9) {
                    String last;

                    @Override
                    public void visitLdcInsn(Object value) {
                        last = value instanceof String s ? s : null;
                    }

                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == Opcodes.ARETURN && last != null && !last.isBlank() && found[0] == null) found[0] = last.trim().replace('.', '/');
                        if (opcode != Opcodes.ARETURN) last = null;
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }

    /**
     * The metadata a {@code DummyModContainer} subclass stores as constants into {@code ModMetadata.modId}, {@code name} and {@code version}, in any
     * of its methods (the constructor, or a static helper building the metadata: Player API); null when it is no such subclass or no constant id.
     */
    public static Container container(byte[] bytes) {
        ClassReader cr = new ClassReader(bytes);
        String sup = cr.getSuperName();
        if (sup == null || !sup.endsWith("/DummyModContainer")) return null;
        String[] meta = new String[4];
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                return new MethodVisitor(Opcodes.ASM9) {
                    String last;
                    String lastStatic;

                    @Override
                    public void visitLdcInsn(Object value) {
                        last = value instanceof String s ? s : null;
                        lastStatic = null;
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
                        if (opcode == Opcodes.GETSTATIC && fdesc.equals("Ljava/lang/String;")) {
                            last = null;
                            lastStatic = owner + "." + fname;
                            return;
                        }
                        if (opcode == Opcodes.PUTFIELD && owner.endsWith("/ModMetadata") && fname.equals("version") && lastStatic != null && meta[3] == null) meta[3] = lastStatic;
                        lastStatic = null;
                        if (opcode == Opcodes.PUTFIELD && owner.endsWith("/ModMetadata") && last != null) {
                            int i = switch (fname) {
                                case "modId" -> 0;
                                case "name" -> 1;
                                case "version" -> 2;
                                default -> -1;
                            };
                            if (i >= 0 && meta[i] == null) meta[i] = last;
                        }
                        last = null;
                    }

                    @Override
                    public void visitInsn(int opcode) {
                        last = null;
                        lastStatic = null;
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String mname, String mdesc, boolean itf) {
                        last = null;
                        lastStatic = null;
                    }

                    @Override
                    public void visitVarInsn(int opcode, int var) {
                        if (opcode != Opcodes.ALOAD) {
                            last = null;
                            lastStatic = null;
                        }
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        if (meta[0] == null || meta[0].isBlank()) return null;
        return new Container(cr.getClassName(), meta[0], meta[1], meta[2], meta[2] == null ? meta[3] : null);
    }

    /**
     * The constant a static {@code String} field of the class holds: its {@code ConstantValue}, or the one constant its static initializer stores
     * into it (a second store, or a store of anything but a constant, gives null).
     */
    public static String staticConstant(byte[] bytes, String field) {
        String[] found = new String[1];
        boolean[] other = new boolean[1];
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public org.objectweb.asm.FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
                if (name.equals(field) && (access & Opcodes.ACC_STATIC) != 0 && value instanceof String v) found[0] = v;
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                if (!name.equals("<clinit>") || found[0] != null) return null;
                return new MethodVisitor(Opcodes.ASM9) {
                    String last;

                    @Override
                    public void visitLdcInsn(Object value) {
                        last = value instanceof String s ? s : null;
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
                        if (opcode == Opcodes.PUTSTATIC && fname.equals(field)) {
                            if (last == null || found[0] != null) other[0] = true;
                            else found[0] = last;
                        }
                        last = null;
                    }

                    @Override
                    public void visitInsn(int opcode) {
                        last = null;
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String mname, String mdesc, boolean itf) {
                        last = null;
                    }

                    @Override
                    public void visitVarInsn(int opcode, int var) {
                        last = null;
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return other[0] ? null : found[0];
    }

    /**
     * Drops the container mods whose id a real {@code @Mod} of the set or a modern mod of the pack has ({@code modernIds}, lower case): the real one
     * wins (logged); FML would have refused two mods of one id. Returns the dropped jars' file names.
     */
    public static List<String> resolve(List<LegacyJar> jars, Set<String> modernIds) {
        Set<String> real = new java.util.HashSet<>();
        for (LegacyJar j : jars) for (LegacyModDecl m : j.mods) real.add(m.legacyId.toLowerCase(Locale.ROOT));
        List<String> dropped = new java.util.ArrayList<>();
        Set<String> taken = new java.util.HashSet<>();
        for (LegacyJar j : jars) {
            if (j.containerMod == null) continue;
            String id = j.containerMod.legacyId.toLowerCase(Locale.ROOT);
            String modern = j.containerMod.modernId();
            String why = real.contains(id) ? "a legacy @Mod of the set has the id" : modernIds.contains(modern) || modernIds.contains(id) ? "a modern mod of the pack has the id"
                    : !taken.add(id) ? "another coremod container of the set has the id" : null;
            if (why == null) continue;
            LOG.info("Legacy Connector: the coremod container {} of {} is not listed as a mod ({}); the jar stays a library", j.containerMod.legacyId, j.fileName(), why);
            j.containerMod = null;
            dropped.add(j.fileName());
        }
        return dropped;
    }
}
