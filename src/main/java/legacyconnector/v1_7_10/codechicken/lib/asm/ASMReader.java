package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.util.Printer;

/**
 * Reads CodeChickenLib's {@code .asm} files: blocks of instructions, each headed by {@code list <name>}, one instruction or label ({@code L...}) a
 * line, {@code #} starting a comment. A line that cannot be read is reported and left out.
 */
public class ASMReader {
    public static Map<String, Integer> opCodes = new HashMap<>();
    /** The kind of node of each opcode, numbered as {@link AbstractInsnNode}'s types. */
    public static byte[] TYPE = new byte[200];

    static {
        for (int op = 0; op < TYPE.length; op++) {
            String name = Printer.OPCODES[op];
            // the short forms (ILOAD_0, LDC_W, ...) and WIDE exist in class files only
            boolean fileOnly = op == 19 || op == 20 || op >= 26 && op <= 45 || op >= 59 && op <= 78 || op == 196;
            if (!name.isEmpty() && !fileOnly) opCodes.put(name, op);
            TYPE[op] = (byte) type(op);
        }
    }

    private static int type(int op) {
        return switch (op) {
            case Opcodes.BIPUSH, Opcodes.SIPUSH, Opcodes.NEWARRAY -> AbstractInsnNode.INT_INSN;
            case Opcodes.LDC -> AbstractInsnNode.LDC_INSN;
            case Opcodes.ILOAD, Opcodes.LLOAD, Opcodes.FLOAD, Opcodes.DLOAD, Opcodes.ALOAD, Opcodes.ISTORE, Opcodes.LSTORE, Opcodes.FSTORE,
                    Opcodes.DSTORE, Opcodes.ASTORE, Opcodes.RET -> AbstractInsnNode.VAR_INSN;
            case Opcodes.IINC -> AbstractInsnNode.IINC_INSN;
            case Opcodes.TABLESWITCH -> AbstractInsnNode.TABLESWITCH_INSN;
            case Opcodes.LOOKUPSWITCH -> AbstractInsnNode.LOOKUPSWITCH_INSN;
            case Opcodes.GETSTATIC, Opcodes.PUTSTATIC, Opcodes.GETFIELD, Opcodes.PUTFIELD -> AbstractInsnNode.FIELD_INSN;
            case Opcodes.INVOKEVIRTUAL, Opcodes.INVOKESPECIAL, Opcodes.INVOKESTATIC, Opcodes.INVOKEINTERFACE -> AbstractInsnNode.METHOD_INSN;
            case Opcodes.INVOKEDYNAMIC -> AbstractInsnNode.INVOKE_DYNAMIC_INSN;
            case Opcodes.NEW, Opcodes.ANEWARRAY, Opcodes.CHECKCAST, Opcodes.INSTANCEOF -> AbstractInsnNode.TYPE_INSN;
            case Opcodes.MULTIANEWARRAY -> AbstractInsnNode.MULTIANEWARRAY_INSN;
            case Opcodes.IFNULL, Opcodes.IFNONNULL -> AbstractInsnNode.JUMP_INSN;
            default -> op >= Opcodes.IFEQ && op <= Opcodes.JSR ? AbstractInsnNode.JUMP_INSN : AbstractInsnNode.INSN;
        };
    }

    /** The blocks of a resource by name; an empty block is left out. */
    public static Map<String, ASMBlock> loadResource(String res) {
        InputStream in = ASMHelper.class.getResourceAsStream(res);
        // one class loader held the library and every mod; here a mod's files are found from the mod's own class
        if (in == null) in = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass().getResourceAsStream(res);
        return loadResource(in, res);
    }

    public static Map<String, ASMBlock> loadResource(InputStream in, String res) {
        Map<String, ASMBlock> blocks = new HashMap<>();
        String name = "unnamed";
        ASMBlock block = new ASMBlock();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in))) {
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                int comment = line.indexOf('#');
                if (comment >= 0) line = line.substring(0, comment);
                line = line.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("list ")) {
                    if (block.list.size() > 0) blocks.put(name, block);
                    name = line.substring(5);
                    block = new ASMBlock();
                    continue;
                }
                try {
                    block.list.add(read(block, line.replace(" : ", ":").split(" ")));
                } catch (Exception e) {
                    ASMHelper.logger.error("Error while reading ASM Block {} from {}, line: {}", name, res, line, e);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read ASM resource: " + res, e);
        }
        if (block.list.size() > 0) blocks.put(name, block);
        return blocks;
    }

    private static AbstractInsnNode read(ASMBlock block, String[] word) throws Exception {
        Integer known = opCodes.get(word[0]);
        if (known == null) {
            if (word[0].equals("LINENUMBER")) return new LineNumberNode(Integer.parseInt(word[1]), block.getOrAdd(word[2]));
            if (!word[0].startsWith("L")) throw new Exception("Unknown opcode " + word[0]);
            return block.getOrAdd(word[0]);
        }
        int op = known;
        return switch (TYPE[op]) {
            case AbstractInsnNode.INSN -> new InsnNode(op);
            case AbstractInsnNode.INT_INSN -> new IntInsnNode(op, Integer.parseInt(word[1]));
            case AbstractInsnNode.VAR_INSN -> new VarInsnNode(op, Integer.parseInt(word[1]));
            case AbstractInsnNode.TYPE_INSN -> new ObfMapping(word[1]).toClassloading().toInsn(op);
            case AbstractInsnNode.FIELD_INSN, AbstractInsnNode.METHOD_INSN -> {
                StringBuilder member = new StringBuilder();
                for (int i = 1; i < word.length; i++) member.append(word[i]);
                yield ObfMapping.fromDesc(member.toString()).toClassloading().toInsn(op);
            }
            case AbstractInsnNode.JUMP_INSN -> new JumpInsnNode(op, block.getOrAdd(word[1]));
            case AbstractInsnNode.LDC_INSN -> new LdcInsnNode(constant(word[1]));
            // as the library did, its mistake included: the one operand read is the amount, and the slot is the opcode's number
            case AbstractInsnNode.IINC_INSN -> new IincInsnNode(op, Integer.parseInt(word[1]));
            case AbstractInsnNode.MULTIANEWARRAY_INSN -> new MultiANewArrayInsnNode(word[1], Integer.parseInt(word[2]));
            default -> throw new Exception("I don't know how to deal with this insn type");
        };
    }

    private static Object constant(String s) {
        if (s.equals("*")) return null; // matches any constant
        if (s.endsWith("\"")) return s.substring(1, s.length() - 1);
        String number = s.substring(0, s.length() - 1);
        if (s.endsWith("L")) return Long.valueOf(number);
        if (s.endsWith("F")) return Float.valueOf(number);
        if (s.endsWith("D")) return Double.valueOf(number);
        if (s.contains(".")) return Double.valueOf(s);
        return Integer.valueOf(s);
    }
}
