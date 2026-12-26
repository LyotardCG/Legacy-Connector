package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.15.2 (Forge 31; 1.15 and 1.15.1 jars, Forge 29 and 30, are taken too) jars: recognised among the {@code mods.toml} jars the inspector takes
 * for the in-place Forge chain, and marked {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_15_2}. The hosted version stays
 * {@link LegacyVersion#V1_20_1}; the marker makes the transformer rename the jar's MCP class names and {@code func_}/{@code field_} ids to Mojang's 1.15.2
 * names ({@code transform.Mcp1165Names.get("1.15.2")}) and run forward stage A0 (1.15.2 to 1.16.5, tables in {@code legacyconnector/forward/1.15.2/}) in front
 * of stages A1, A2, B, C and D. See docs/wiki/Legacy-1.15.2.md.
 *
 * <p>The inspector asks this class before {@link Mc1165Jars}, whose "MCP names, never 1.17+" rule would otherwise take these jars as 1.16.5 ones.
 * Switching it off ({@code versions.minecraft1152=false}) leaves them to that rule, as before.</p>
 */
public final class Mc1152Jars {
    /** The folder {@code mods/1.15.2/} holds 1.15.2 jars only. */
    public static final String FOLDER = "1.15.2";
    public static final String CONFIG_KEY = "versions.minecraft1152";

    private static volatile boolean configured = true;

    private Mc1152Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.15.2 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1152.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /**
     * Why a {@code mods.toml} jar is a Minecraft 1.15 jar, or null. {@code mc} is the {@code minecraft} dependency range (null: none declared),
     * {@code forgeMajor} the lower bound of the Forge (or loader) range (-1: none).
     * <ol>
     *   <li>a {@code minecraft} range that contains a 1.15 version and no 1.16 or later one ({@code [1.15.2,1.16)}, {@code 1.15.2});</li>
     *   <li>a range that holds 1.15 and later versions ({@code [1.15,)}, {@code [1.15.2,1.16]}), or no range (or a wide one) and Forge 31 or older, with classes
     *   that use an MCP class or SRG method 1.16 removed ({@link #classEvidence}) and none only 1.16 has: a lax Forge range alone is no evidence;</li>
     *   <li>a range that names 1.14 only, with classes that use methods 1.15 added ({@link Mc1144Jars#idSince115});</li>
     *   <li>no other evidence and the file sitting in {@code mods/1.15.2/}.</li>
     * </ol>
     * A range that holds 1.16 as well ({@code [1.15.2,)}) without 1.15 classes is left to {@link Mc1165Jars}.
     */
    static String evidence(ZipFile zip, Path path, String mc, int forgeMajor) throws IOException {
        if (!enabled()) return null;
        if (mc != null && mc.contains("${")) mc = null;
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*");
        if (!wide) {
            boolean has115 = names115(mc);
            boolean later = Mc1165Jars.names116(mc) || laterThan116(mc);
            boolean stale = !has115 && !later && Mc1144Jars.names114(mc);   // the range of the 1.14 build, never raised
            if (!has115 && !stale) return null;
            if (Mc1165Jars.only116(zip) != null || Mc1165Jars.mojangApi(zip) != null) return null;
            if (stale) {
                String id = Mc1144Jars.idSince115(zip);
                return id != null ? "classes use " + id + " (a method Minecraft 1.15 added), mods.toml still says minecraft " + mc.strip() : null;
            }
            if (!later) return "mods.toml depends on minecraft " + mc.strip();
            // a range that holds 1.15 and later versions ([1.15,), [1.15.2,1.16]): the classes decide, as for no range
            String marker = classEvidence(zip);
            return marker != null ? "mods.toml allows minecraft " + mc.strip() + ", " + marker : null;
        }
        // a lax Forge range alone proves nothing ([28,) and [31,) are also 1.16 builds): only classes that exist in 1.15 and not in 1.16 do
        if (forgeMajor <= 31 && Mc1165Jars.only116(zip) == null && Mc1165Jars.mojangApi(zip) == null) {
            String marker = classEvidence(zip);
            if (marker != null) return marker;
        }
        if (forgeMajor < 0 && path != null && path.getParent() != null && path.getParent().getFileName() != null
                && path.getParent().getFileName().toString().equals(FOLDER) && Mc1165Jars.mojangApi(zip) == null) return "the file is in mods/" + FOLDER + "/";
        return null;
    }

    /**
     * MCP classes of 1.15 (and older) that 1.16 renamed or removed: {@code Vec3d} became {@code Vector3d}, {@code Block.Properties} {@code AbstractBlock.Properties},
     * the client's vector classes moved to {@code util.math.vector}, dimensions became data, DataFixerUpper 2's {@code Dynamic} moved to {@code com.mojang.serialization}.
     */
    static final String[] MCP_ONLY_115 = {"net/minecraft/util/math/Vec3d", "net/minecraft/block/Block$Properties", "net/minecraft/entity/SharedMonsterAttributes",
            "net/minecraft/client/renderer/Vector3f", "net/minecraft/client/renderer/Vector4f", "net/minecraft/client/renderer/Matrix4f",
            "net/minecraft/client/renderer/Quaternion", "net/minecraft/world/dimension/Dimension", "net/minecraft/world/biome/Biome$SpawnListEntry",
            "net/minecraft/entity/ai/attributes/IAttributeInstance", "net/minecraft/entity/ai/attributes/AbstractAttributeMap",
            "net/minecraft/tags/ItemTags$Wrapper", "net/minecraft/tags/BlockTags$Wrapper", "com/mojang/datafixers/Dynamic",
            "net/minecraft/fluid/IFluidState", "net/minecraft/world/WorldType", "net/minecraft/world/storage/WorldInfo"};

    /**
     * SRG method ids of 1.15 that 1.16 does not have (its text, font and block entity methods took new signatures and ids): the commonest in a 200-jar
     * 1.15.2 corpus, which also catches the jars that name no 1.15-only class (GUI and HUD mods). A 1.16 build references none of them.
     */
    static final java.util.Set<String> SRG_ONLY_115 = java.util.Set.of("func_150254_d", "func_175063_a", "func_180425_c", "func_211126_b", "func_211708_a",
            "func_78271_c", "func_199885_a", "func_150238_a", "func_150257_a", "func_150258_a", "func_145839_a", "func_186058_p",
            // with its descriptor: sendMessage(text) kept its id when 1.16 added the sender to it
            "func_145747_a(Lnet/minecraft/util/text/ITextComponent;)V",
            // with its owner: Forge 32 moved the command dispatcher from the server starting event to RegisterCommandsEvent
            "net/minecraftforge/fml/event/server/FMLServerStartingEvent.getCommandDispatcher()Lcom/mojang/brigadier/CommandDispatcher;",
            // 1.16 made the firework's particle ask for the client's world
            "net/minecraft/client/particle/FireworkParticle$Starter.<init>(Lnet/minecraft/world/World;DDDDDDLnet/minecraft/client/particle/ParticleManager;Lnet/minecraft/nbt/CompoundNBT;)V");

    /** Why the jar's classes are 1.15 ones (a removed MCP class, else a removed SRG method id they call or override), or null. */
    static String classEvidence(ZipFile zip) throws IOException {
        String marker = only115(zip);
        if (marker != null) return "classes use " + marker.replace('/', '.') + " (a Minecraft 1.15 MCP class 1.16 removed)";
        String id = srg115(zip);
        return id != null ? "classes use " + id + " (a Minecraft 1.15 SRG method 1.16 does not have)" : null;
    }

    /** The first id of {@link #SRG_ONLY_115} a class of the jar calls (a member reference) or declares, or null. */
    static String srg115(ZipFile zip) throws IOException {
        return srgMember(zip, SRG_ONLY_115);
    }

    /** The first of {@code ids} a class of the jar calls (a member reference) or declares, or null ({@link Mc1144Jars} asks with 1.14's); an entry may carry its descriptor, and its owner too. */
    static String srgMember(ZipFile zip, java.util.Set<String> ids) throws IOException {
        for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            java.util.zip.ZipEntry e = en.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
            byte[] bytes;
            try (java.io.InputStream in = zip.getInputStream(e)) {
                bytes = in.readAllBytes();
            }
            String id = srgMember(bytes, ids);
            if (id != null) return id;
        }
        return null;
    }

    static String srgMember(byte[] bytes, java.util.Set<String> ids) {
        try {
            org.objectweb.asm.ClassReader cr = new org.objectweb.asm.ClassReader(bytes);
            char[] buf = new char[cr.getMaxStringLength()];
            for (int i = 1; i < cr.getItemCount(); i++) {
                int offset = cr.getItem(i);
                if (offset > 0 && bytes[offset - 1] == 10) {   // CONSTANT_Methodref: owner.name(descriptor)
                    int nameAndType = cr.getItem(cr.readUnsignedShort(offset + 2));
                    String member = cr.readClass(offset, buf) + "." + cr.readUTF8(nameAndType, buf) + cr.readUTF8(nameAndType + 2, buf);
                    if (ids.contains(member)) return member;
                    continue;
                }
                if (offset <= 0 || bytes[offset - 1] != 12) continue;   // CONSTANT_NameAndType: the member's name
                String name = cr.readUTF8(offset, buf);
                if (ids.contains(name)) return name;
                if (ids.contains(name + cr.readUTF8(offset + 2, buf))) return name;
            }
            String[] found = new String[1];
            cr.accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
                @Override
                public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    if (found[0] == null && (ids.contains(name) || ids.contains(name + descriptor))) found[0] = name;
                    return null;
                }
            }, org.objectweb.asm.ClassReader.SKIP_CODE | org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
            return found[0];
        } catch (RuntimeException e) {
            return null;   // not a class ASM can read
        }
    }

    /** The first class of {@link #MCP_ONLY_115} the jar's classes reference, or null. */
    static String only115(ZipFile zip) throws IOException {
        for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            for (String marker : MCP_ONLY_115) if (refs.contains(marker)) return marker;
        }
        return null;
    }

    /** True when a Maven range contains a 1.15 version, or a bare version list names one. */
    static boolean names115(String mc) {
        for (int patch = 2; patch >= 0; patch--) if (LegacyJarInspector.rangeContains(mc, new int[] {1, 15, patch})) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        for (String part : mc.split(",")) if (part.strip().matches("1\\.15(\\.[0-2])?")) return true;
        return false;
    }

    private static boolean laterThan116(String mc) {
        for (int[] v : new int[][] {{1, 17, 1}, {1, 18, 2}, {1, 19, 2}, {1, 20, 1}}) if (LegacyJarInspector.rangeContains(mc, v)) return true;
        return false;
    }
}
