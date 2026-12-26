package org.kylebeep.legacyconnector.loader;

import com.google.gson.JsonObject;
import org.kylebeep.legacyconnector.loader.transform.Notch125To147;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.3.2 (ModLoader and Forge 4.x / FML), a SOURCE version hosted as 1.4.7 after {@code transform.Notch125To147} renamed it with the table
 * {@code mappings/1.3.2/notch-to-147.tsv} (docs/wiki/Legacy-1.3.2.md). The jar names the game by the obfuscation of 1.3.2; the rows of that table (every obfuscated
 * member and class of 1.3.2) are the fingerprint, so no derived data of its own is committed: the share of a jar's references to obfuscated members that resolve in it
 * tells 1.3.2 from 1.2.5, 1.4.7, 1.5.2 and 1.6.4. Without the table (a build made without the Ornithe download) nothing is detected and 1.3.2 jars are not claimed.
 */
public final class Mc132Jars {
    /** Folder of {@code mods/} whose jars are taken as 1.3.2 without the fingerprint. */
    public static final String FOLDER = "1.3.2";
    public static final String CONFIG_KEY = "versions.minecraft132";
    public static final String PROPERTY = LoaderFlags.MC132.property();
    /** Share of obfuscated member references that must resolve in the 1.3.2 names, and the lead it needs over every other version's share. */
    static final double MIN_SHARE = 0.6;
    static final double LEAD = 0.15;
    static final int MIN_REFS = 15;
    /** Marker of a hosted 1.3.2 mod in the report. */
    public static final String EXPERIMENTAL_NOTE = "alpha (Minecraft 1.3.2): hosted as 1.4.7 after a name rewrite, expect a mod that loads and then does little";

    private static volatile boolean configured = true;

    private Mc132Jars() {}

    public static void configure(java.util.Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is Minecraft 1.3.2 hosting on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC132.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    public static final String HOW_TO_ENABLE = "Minecraft 1.3.2 support is switched off: set " + CONFIG_KEY + "=true in config/legacyconnector.properties";

    /** The reason a jar of 1.3.2 is reported instead of hosted: prefix of the evidence handed to {@link Mc125Jars#record}. */
    static final String PREFIX = "1.3.2: ";

    /** The share of the jar's references to obfuscated game members that resolve in the 1.3.2 names, or -1 when there are too few to say (or no table). */
    static double score(ZipFile zip) {
        Notch125To147.Table table = Notch125To147.table132();
        if (table == null) return -1;
        Set<String> own = new HashSet<>();
        Enumeration<? extends ZipEntry> en = zip.entries();
        while (en.hasMoreElements()) {
            String n = en.nextElement().getName();
            if (n.endsWith(".class")) own.add(n.substring(0, n.length() - 6));
        }
        int[] hits = new int[2]; // total, resolved
        en = zip.entries();
        while (en.hasMoreElements()) {
            ZipEntry entry = en.nextElement();
            if (entry.isDirectory() || !entry.getName().endsWith(".class")) continue;
            try (InputStream in = zip.getInputStream(entry)) {
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String mname, String mdesc, boolean itf) {
                                count(owner, mname, mdesc);
                            }

                            @Override
                            public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
                                count(owner, fname, fdesc);
                            }

                            private void count(String owner, String mname, String mdesc) {
                                if (owner.indexOf('/') >= 0 || own.contains(owner) || mname.length() > 3 || mname.startsWith("<")) return;
                                hits[0]++;
                                // a member inherited from a superclass is named through the receiver's class (EntityPlayer.posX is declared in Entity)
                                if (table.knows(owner, mname, mdesc) || (table.hasClass(owner) && table.knowsLoose(mname, mdesc))) hits[1]++;
                            }
                        };
                    }
                }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            } catch (IOException | RuntimeException e) {
                // an unreadable class does not count
            }
        }
        return hits[0] < MIN_REFS ? -1 : hits[1] / (double) hits[0];
    }

    private static final java.util.regex.Pattern VERSION = java.util.regex.Pattern.compile("\\[?\\s*1\\.3(\\.2)?\\s*\\]?");
    private static final java.util.regex.Pattern FILE_NAME = java.util.regex.Pattern.compile("(^|[^0-9.])1\\.3\\.2([^0-9]|$)|mc132|mc1\\.3\\.2");

    private static boolean declared(java.util.List<LegacyModDecl> decls, Map<String, JsonObject> infos) {
        for (LegacyModDecl decl : decls) {
            if (decl.acceptedMinecraftVersions != null && VERSION.matcher(decl.acceptedMinecraftVersions.trim()).matches()) return true;
        }
        for (JsonObject info : infos.values()) {
            if (info.has("mcversion") && info.get("mcversion").isJsonPrimitive() && VERSION.matcher(info.get("mcversion").getAsString().trim()).matches()) return true;
        }
        return false;
    }

    /** Versions after 1.3.2 whose mods name the game's classes with their packages and its members by SRG id. */
    private static final java.util.List<String> PACKAGED = java.util.List.of("1.5.2", "1.6.4", "1.7.10");

    /**
     * Do the jar's own references prove a later version than 1.3.2? Mods of 1.3.2 name the game by its obfuscation, so they never refer to
     * {@code net/minecraft/item/ItemStack.func_77973_b}; mods made since 1.5 do. Asked of the name tables of {@link #PACKAGED}: at least {@link #MIN_REFS} references must have
     * both the class and the member there, and they must be {@link #MIN_SHARE} of all references of that form. Flat names ({@code net/minecraft/src/}) prove nothing.
     */
    static boolean namesOfLaterVersion(ZipFile zip) {
        java.util.List<org.kylebeep.legacyconnector.loader.mapping.NotchNames> tables = PACKAGED.stream()
                .map(org.kylebeep.legacyconnector.loader.mapping.NotchNames::get).toList();
        int[] hits = new int[tables.size()];
        int[] total = {0};
        Enumeration<? extends ZipEntry> en = zip.entries();
        while (en.hasMoreElements()) {
            ZipEntry entry = en.nextElement();
            if (entry.isDirectory() || !entry.getName().endsWith(".class")) continue;
            try (InputStream in = zip.getInputStream(entry)) {
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String mname, String mdesc, boolean itf) {
                                count(owner, mname);
                            }

                            @Override
                            public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
                                count(owner, fname);
                            }

                            private void count(String owner, String member) {
                                if (!owner.startsWith("net/minecraft/") || owner.startsWith("net/minecraft/src/")) return;
                                if (!member.startsWith("func_") && !member.startsWith("field_")) return;
                                total[0]++;
                                for (int i = 0; i < hits.length; i++) {
                                    String notch = tables.get(i).notchClass(owner);
                                    // Minecraft and MinecraftServer have their full names in 1.3.2 already
                                    if (notch != null && !notch.equals(owner) && tables.get(i).hasSrgName(member)) hits[i]++;
                                }
                            }
                        };
                    }
                }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            } catch (IOException | RuntimeException e) {
                // an unreadable class does not count
            }
        }
        for (int h : hits) if (h >= MIN_REFS && h >= MIN_SHARE * total[0]) return true;
        return false;
    }

    /**
     * Evidence text when the jar is a 1.3.2 jar, else null. {@code others} are the shares of the 1.4.7, 1.5.2 and 1.6.4 tables ({@code NotchFingerprint.scores}, or null)
     * and the 1.2.5, 1.1 and 1.0 shares ({@link Mc125Jars#score}, {@link McEarlyJars#measure}): a jar needs {@link #MIN_SHARE} here and a {@link #LEAD} over each of them. A jar with too few references to count is
     * taken when it sits in {@code mods/1.3.2/} or declares 1.3 / 1.3.2 (mcmod.info, {@code @Mod}) or says 1.3.2 in its file name, no other table fits it clearly and its own
     * references do not prove a later version ({@link #namesOfLaterVersion}).
     */
    static String evidence(ZipFile zip, LegacyJar jar, java.util.List<LegacyModDecl> decls, Path path, Map<String, JsonObject> infos, java.util.function.Supplier<double[]> others) {
        if (!Notch125To147.available(LegacyVersion.V1_3_2)) return null;
        Path folder = path.getParent() == null ? null : path.getParent().getFileName();
        if (folder != null && folder.toString().equals(FOLDER) && !McEarlyJars.misfiled(zip, LegacyVersion.V1_3_2)) return "in mods/" + FOLDER;
        McEarlyJars.Era era = folder == null ? null : McEarlyJars.ofFolder(folder.toString());
        if (era != null && !McEarlyJars.misfiled(zip, era.version)) return null; // mods/1.1 and mods/1.0: the folder decides
        double share = score(zip);
        // cheap exits before the other versions' tables are consulted (every FML jar of a pack passes here): nothing of 1.3.2 in it, and no declared version or file name hint
        if (share >= 0 && share < 0.25) return null;
        if (share < 0 && !declared(decls, infos) && !FILE_NAME.matcher(jar.fileName().toLowerCase()).find()) return null;
        double[] o = others.get();
        double best = Math.max(o == null ? -1 : java.util.Arrays.stream(o).max().orElse(-1), Mc125Jars.score(zip));
        // 1.1 and 1.0 are asked after this one, so a jar that fits them as well must not be claimed here
        for (McEarlyJars.Era e : McEarlyJars.Era.values()) best = Math.max(best, McEarlyJars.measure(e, zip)[0]);
        if (share >= MIN_SHARE) {
            if (best + LEAD >= share) return null;
            return "obfuscated names match Minecraft 1.3.2 (" + Math.round(share * 100) + "% of the member references)";
        }
        if (share < 0 || share >= 0.25) {
            // too few references to say (or a partial fit): a declared version or the file name decides when no other release fits better
            if (best >= MIN_SHARE || (share >= 0 && best >= share)) return null;
            if (namesOfLaterVersion(zip)) return null; // a declaration nobody updated
            if (declared(decls, infos)) return "declares Minecraft 1.3" + (share >= 0 ? " (" + Math.round(share * 100) + "% of the member references match)" : "");
            if (FILE_NAME.matcher(jar.fileName().toLowerCase()).find()) return "file name says Minecraft 1.3.2" + (share >= 0 ? " (" + Math.round(share * 100) + "% of the member references match)" : "");
        }
        return null;
    }

    /** The line the compatibility report shows for a 1.3.2 jar that is recognised but not hosted. */
    static String reportLine(String fileName, String evidence) {
        return fileName + ": Minecraft 1.3.2 (" + (enabled() ? "not supported" : "support is switched off") + "): " + evidence + "; not loaded"
                + (enabled() ? "" : " (" + HOW_TO_ENABLE + ")");
    }
}
