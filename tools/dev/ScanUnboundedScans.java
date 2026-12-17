import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * Finds world scans in legacy mod jars that have no bound: a loop that steps an int by +-1, reads the world at it (1.7.10/1.12.2 block getters,
 * SRG names) and never compares that int with anything. Such loops relied on 1.7.10's world (bedrock at y=0, air outside 0-255) to end; in a
 * world without a floor (void and sky worlds, moving contraptions' sub-levels) they can spin forever.
 *
 * Run: java -cp asm.jar;asm-tree.jar tools/dev/ScanUnboundedScans.java <jar or dir>... > out.tsv
 * Output: jar, class.method, step (+1/-1), world reads in the loop, nested jars included.
 */
public final class ScanUnboundedScans {
    private static final Map<String, String> READS = Map.ofEntries(
            Map.entry("func_147439_a", "getBlock"), Map.entry("func_147437_c", "isAirBlock"), Map.entry("func_72805_g", "getBlockMetadata"),
            Map.entry("func_147438_o", "getTileEntity"), Map.entry("func_72798_a", "getBlockId"), Map.entry("func_72799_c", "isAirBlock(1.6)"),
            Map.entry("func_72803_f", "getBlockMaterial"), Map.entry("func_180495_p", "getBlockState"), Map.entry("func_175623_d", "isAirBlock(1.12)"),
            Map.entry("func_175625_s", "getTileEntity(1.12)"), Map.entry("func_147445_c", "isSideSolid?"), Map.entry("isSideSolid", "isSideSolid"),
            Map.entry("isAirBlock", "isAirBlock(mcp)"), Map.entry("getBlock", "getBlock(mcp)"), Map.entry("getBlockState", "getBlockState(mcp)"),
            Map.entry("func_147439_aa", "x"));

    public static void main(String[] args) throws IOException {
        for (String a : args) {
            Path p = Path.of(a);
            if (Files.isDirectory(p)) {
                try (var s = Files.walk(p)) {
                    for (Path j : s.filter(f -> f.toString().endsWith(".jar")).sorted().toList()) scanJar(j);
                }
            } else scanJar(p);
        }
    }

    private static void scanJar(Path jar) {
        try (InputStream in = Files.newInputStream(jar)) {
            scanZip(jar.getFileName().toString(), in, 0);
        } catch (IOException | RuntimeException e) {
            System.err.println("skip " + jar + ": " + e);
        }
    }

    private static void scanZip(String label, InputStream raw, int depth) throws IOException {
        ZipInputStream zin = new ZipInputStream(raw);
        for (ZipEntry e; (e = zin.getNextEntry()) != null; ) {
            String n = e.getName();
            if (n.endsWith(".class")) {
                try {
                    scanClass(label, zin.readAllBytes());
                } catch (RuntimeException ex) {
                    // unreadable class: skip
                }
            } else if (n.endsWith(".jar") && depth < 2) {
                scanZip(label + "!" + n, new java.io.ByteArrayInputStream(zin.readAllBytes()), depth + 1);
            }
        }
    }

    private static void scanClass(String label, byte[] bytes) {
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(cn, ClassReader.SKIP_DEBUG);
        for (MethodNode m : cn.methods) {
            InsnList list = m.instructions;
            if (list.size() == 0) continue;
            AbstractInsnNode[] insns = list.toArray();
            Frame<SourceValue>[] frames = null;
            for (int i = 0; i < insns.length; i++) {
                if (!(insns[i] instanceof JumpInsnNode jump)) continue;
                int target = list.indexOf(jump.label);
                if (target >= i) continue; // forward jump: not a loop
                int from = target, to = i;
                // the loop's body: [target, i]; find +-1 steps
                Set<String> reads = new TreeSet<>();
                List<int[]> steps = new ArrayList<>();
                for (int k = from; k <= to; k++) {
                    AbstractInsnNode n = insns[k];
                    if (n instanceof IincInsnNode inc && (inc.incr == 1 || inc.incr == -1)) steps.add(new int[] {inc.var, inc.incr});
                    if (n instanceof MethodInsnNode mi) {
                        String r = READS.get(mi.name);
                        if (r != null && worldOwner(mi.owner)) reads.add(r);
                    }
                }
                if (reads.isEmpty() || steps.isEmpty()) continue;
                if (frames == null) {
                    try {
                        frames = new Analyzer<>(new SourceInterpreter()).analyze(cn.name, m);
                    } catch (AnalyzerException ex) {
                        break;
                    }
                }
                // a loop that some stepped counter bounds ends whatever the world holds
                boolean counted = false;
                for (int[] st : steps) if (bounded(frames, insns, from, to, st[0])) counted = true;
                if (counted) continue;
                // the risky shape: every exit of the loop depends on what the world answered (or there is no exit at all)
                boolean worldExit = false, otherExit = false;
                for (int k = from; k <= to; k++) {
                    if (!(insns[k] instanceof JumpInsnNode j) || j.getOpcode() == Opcodes.GOTO) continue;
                    int t = list.indexOf(j.label);
                    if (t >= from && t <= to) continue; // stays in the loop
                    Frame<SourceValue> f = frames[k];
                    if (f == null) continue;
                    boolean w = false;
                    int operands = j.getOpcode() >= Opcodes.IF_ICMPEQ && j.getOpcode() <= Opcodes.IF_ACMPNE ? 2 : 1;
                    for (int o = 0; o < operands && o < f.getStackSize(); o++) w |= fromRead(frames, list, f.getStack(f.getStackSize() - 1 - o), 6);
                    if (w) worldExit = true;
                    else otherExit = true;
                }
                // the loop's own test (the back jump) counts as an exit too when it is conditional
                if (jump.getOpcode() != Opcodes.GOTO && frames[i] != null) {
                    Frame<SourceValue> f = frames[i];
                    boolean w = false;
                    int operands = jump.getOpcode() >= Opcodes.IF_ICMPEQ && jump.getOpcode() <= Opcodes.IF_ACMPNE ? 2 : 1;
                    for (int o = 0; o < operands && o < f.getStackSize(); o++) w |= fromRead(frames, list, f.getStack(f.getStackSize() - 1 - o), 6);
                    if (w) worldExit = true;
                    else otherExit = true;
                }
                if (!worldExit || otherExit) continue;
                for (int[] st : steps) {
                    System.out.println(label + "\t" + cn.name.replace('/', '.') + "." + m.name + m.desc + "\t" + (st[1] > 0 ? "+1" : "-1") + "\t" + String.join(",", reads));
                }
            }
        }
    }

    private static boolean worldOwner(String owner) {
        return owner.contains("World") || owner.contains("IBlockAccess") || owner.contains("ChunkCache") || owner.contains("IBlockReader")
                || owner.startsWith("net/minecraft/world") || owner.startsWith("net/minecraft/src");
    }

    /** Whether the value derives from a world read (the read itself, a call on its result, a field of it, a comparison of it). */
    private static boolean fromRead(Frame<SourceValue>[] frames, InsnList list, SourceValue v, int depth) {
        for (AbstractInsnNode src : v.insns) {
            if (src instanceof MethodInsnNode mi && READS.containsKey(mi.name) && worldOwner(mi.owner)) return true;
            if (depth == 0) continue;
            int consumed;
            if (src instanceof MethodInsnNode mi) consumed = org.objectweb.asm.Type.getArgumentTypes(mi.desc).length + (mi.getOpcode() == Opcodes.INVOKESTATIC ? 0 : 1);
            else {
                int op = src.getOpcode();
                if (op == Opcodes.GETFIELD || op == Opcodes.CHECKCAST || op == Opcodes.INSTANCEOF || op == Opcodes.ARRAYLENGTH
                        || op >= Opcodes.INEG && op <= Opcodes.DNEG || op >= Opcodes.I2L && op <= Opcodes.I2S) consumed = 1;
                else if (op >= Opcodes.IADD && op <= Opcodes.LXOR || op == Opcodes.LCMP || op >= Opcodes.FCMPL && op <= Opcodes.DCMPG
                        || op >= Opcodes.IALOAD && op <= Opcodes.SALOAD) consumed = 2;
                else continue;
            }
            Frame<SourceValue> f = frames[list.indexOf(src)];
            if (f == null) continue;
            for (int o = 0; o < consumed && o < f.getStackSize(); o++) if (fromRead(frames, list, f.getStack(f.getStackSize() - 1 - o), depth - 1)) return true;
        }
        return false;
    }

    /** True when some conditional jump in the loop body compares a value computed from var (data flow, not just a nearby load). */
    private static boolean bounded(Frame<SourceValue>[] frames, AbstractInsnNode[] insns, int from, int to, int var) {
        for (int k = from; k <= to; k++) {
            if (!(insns[k] instanceof JumpInsnNode j) || j.getOpcode() == Opcodes.GOTO || j.getOpcode() == Opcodes.JSR) continue;
            Frame<SourceValue> f = frames[k];
            if (f == null) continue;
            int operands = j.getOpcode() >= Opcodes.IF_ICMPEQ && j.getOpcode() <= Opcodes.IF_ACMPNE ? 2 : 1;
            for (int o = 0; o < operands && o < f.getStackSize(); o++) {
                if (fromVar(frames, insns, f.getStack(f.getStackSize() - 1 - o), var, 4)) return true;
            }
        }
        return false;
    }

    /** Whether the value comes from a load of var, directly or through arithmetic and conversions (y - 1, (double) y, y + dy). */
    private static boolean fromVar(Frame<SourceValue>[] frames, AbstractInsnNode[] insns, SourceValue v, int var, int depth) {
        for (AbstractInsnNode src : v.insns) {
            if (src instanceof VarInsnNode l && l.getOpcode() == Opcodes.ILOAD && l.var == var) return true;
            int op = src.getOpcode();
            boolean arith = op >= Opcodes.IADD && op <= Opcodes.LXOR || op >= Opcodes.I2L && op <= Opcodes.I2S || op == Opcodes.LCMP
                    || op >= Opcodes.FCMPL && op <= Opcodes.DCMPG;
            if (!arith || depth == 0) continue;
            int idx = java.util.Arrays.asList(insns).indexOf(src);
            Frame<SourceValue> f = idx >= 0 ? frames[idx] : null;
            if (f == null) continue;
            int n = Math.min(2, f.getStackSize());
            for (int o = 0; o < n; o++) if (fromVar(frames, insns, f.getStack(f.getStackSize() - 1 - o), var, depth - 1)) return true;
        }
        return false;
    }
}
