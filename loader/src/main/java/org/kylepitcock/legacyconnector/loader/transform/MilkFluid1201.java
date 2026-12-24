package org.kylepitcock.legacyconnector.loader.transform;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Whether a translated in-place jar uses the milk fluid. NeoForge registers its milk fluid (and so fills the {@code c:milk} fluid tag) only when a mod
 * calls {@code NeoForgeMod.enableMilkFluid()}, as Forge did. A legacy mod's own call still works (Forge's {@code ForgeMod} is NeoForge's), but data
 * and code that only name the fluid (a recipe or tag reading {@code forge:milk}, Forge's {@code ForgeMod.MILK}, {@code Tags.Fluids.MILK}) found it
 * because another mod of their pack enabled it. The jar that names it gets the marker {@link #RESOURCE}; the runtime enables the fluid for it
 * ({@code v1_20_1.migrate.MilkFluid1201}), as a native mod that uses milk does.
 */
public final class MilkFluid1201 {
    private MilkFluid1201() {}

    public static final String RESOURCE = "META-INF/legacyconnector/milk-fluid.txt";

    private static final Set<String> IDS = Set.of("forge:milk", "c:milk");
    private static final Pattern DATA_ID = Pattern.compile("\"#?(forge|c):milk\"");
    private static final Pattern TAG_FILE = Pattern.compile("data/(forge|c)/tags/fluids?/milk\\.json");
    private static final String NEOFORGE_MOD = "net/neoforged/neoforge/common/NeoForgeMod";
    private static final String FLUID_TAGS = "net/neoforged/neoforge/common/Tags$Fluids";

    /** The marker (one line per reason found), or null when the jar does not name the milk fluid. */
    public static byte[] scan(Iterable<ClassNode> nodes, Map<String, byte[]> resources) {
        Set<String> why = new TreeSet<>();
        for (ClassNode c : nodes) {
            for (MethodNode m : c.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    String reason = reason(in);
                    if (reason != null) why.add(reason + " in " + c.name);
                }
            }
        }
        for (var e : resources.entrySet()) {
            String name = e.getKey();
            if (!name.startsWith("data/") || !name.endsWith(".json")) continue;
            if (TAG_FILE.matcher(name).matches() || DATA_ID.matcher(new String(e.getValue(), StandardCharsets.UTF_8)).find()) why.add("data " + name);
        }
        if (why.isEmpty()) return null;
        return (String.join("\n", why) + "\n").getBytes(StandardCharsets.UTF_8);
    }

    static String reason(AbstractInsnNode in) {
        if (in instanceof FieldInsnNode f) {
            if (f.owner.equals(NEOFORGE_MOD) && (f.name.equals("MILK") || f.name.equals("FLOWING_MILK") || f.name.equals("MILK_TYPE"))) return f.owner + "." + f.name;
            if (f.owner.equals(FLUID_TAGS) && f.name.equals("MILK")) return f.owner + "." + f.name;
        } else if (in instanceof LdcInsnNode l && l.cst instanceof String s) {
            if (IDS.contains(s)) return "\"" + s + "\"";
            // a 1.17 fluid tag field read by name (Tags1171.forgeFluidField("MILK"))
            if (s.equalsIgnoreCase("milk") && in.getNext() instanceof MethodInsnNode call && call.name.equals("forgeFluidField")) return "Tags.Fluids.MILK";
        }
        return null;
    }
}
