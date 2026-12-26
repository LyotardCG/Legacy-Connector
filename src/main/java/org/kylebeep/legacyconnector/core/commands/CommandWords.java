package org.kylebeep.legacyconnector.core.commands;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.Interpreter;
import org.objectweb.asm.tree.analysis.Value;

/**
 * The words an old command accepts, read from its own code. Many old commands offer no completion and name their words nowhere, but their code
 * compares the typed text with them ({@code args[0].equals("reset")}, a switch over strings, {@code SomeEnum.valueOf(args[1])}). The method is walked
 * with the words typed so far as known values and the word under the cursor as the wanted one, so only what the code asks after those words is
 * offered. Nothing of the command runs; what the walk can not know takes both ways.
 */
public final class CommandWords {
    /** Stands for the names of the players online. */
    public static final String PLAYER = "\u0000player";

    private static final int MAX_STEPS = 60_000;
    private static final int MAX_DEPTH = 3;
    /** Loop counters are followed this far; past it they are unknown, so a loop with an unknown end is walked a few times only. */
    private static final int MAX_COUNT = 16;
    /** A command may ask for more words than typed so far before it reads this one. */
    private static final int WORDS_AFTER = 3;

    /** The word under the cursor. */
    private static final Object WANTED = new Object();
    /** The answer to "the player of that name" for a word that is no player's name. */
    private static final Object NOBODY = new Object();

    /** The answer of a comparison of the wanted word with a word of the command. */
    private record Same(String word) {}

    /** {@code known}: an Integer, a String, a list (an array's values), {@link #WANTED}, {@link #NOBODY}, a {@link Same}, or null = unknown. */
    record Val(int size, Object known) implements Value {
        @Override
        public int getSize() {
            return size;
        }
    }

    private static final Val UNKNOWN = new Val(1, null);
    private static final Val UNKNOWN_WIDE = new Val(2, null);

    private record State(int at, Frame<Val> frame, String chosen, Path path) {}

    /** A stretch of one way through the command, between two forks, with the words asked for on it. */
    private static final class Path {
        final List<Path> from = new ArrayList<>();
        final Set<String> words = new LinkedHashSet<>();
        /** The way compares a player's name with the command's own words; the name was one of them, or was looked up as a player. */
        boolean nameAsked, nameMatched;
        boolean good, astray;

        Path fork() {
            Path next = new Path();
            next.from.add(this);
            next.nameAsked = nameAsked;
            next.nameMatched = nameMatched;
            return next;
        }

        /** The way takes a player's name for a word of the command, and it is none. */
        boolean mistaken() {
            return nameAsked && !nameMatched;
        }
    }

    private static final Map<List<Object>, List<String>> ANSWERS = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<List<Object>, List<String>> eldest) {
            return size() > 128;
        }
    });

    private final Class<?> self;
    private final Predicate<String> isPlayer;
    private final Map<Class<?>, List<MethodNode>> code = new HashMap<>();
    /** Every word compared with, in the order of the code; the ones a whole way through the command was found for; the ones that led nowhere. */
    private final Set<String> compared = new LinkedHashSet<>();
    private final Set<String> accepted = new HashSet<>();
    private final Set<String> refused = new HashSet<>();
    private int steps;
    /** Words asked for on a way that ends well, and on one that mistook a player's name ("/x Steve colour" is no "/x colour"). */
    private final Set<String> good = new HashSet<>();
    private final Set<String> astray = new HashSet<>();

    private CommandWords(Class<?> self, Predicate<String> isPlayer) {
        this.self = self;
        this.isPlayer = isPlayer;
    }

    /**
     * The words the command's method compares the last of {@code typed} with, given the ones before it ({@link #PLAYER} for a player's name).
     *
     * @param method the method that runs the command; its last parameter is the {@code String[]}
     * @param isPlayer whether a typed word stands for a player who is online
     */
    public static List<String> of(Class<?> command, String method, String[] typed, Predicate<String> isPlayer) {
        if (typed.length == 0) return List.of();
        List<Object> key = new ArrayList<>(List.of(command, method));
        for (int i = 0; i < typed.length - 1; i++) {
            key.add(typed[i]);
            key.add(isPlayer.test(typed[i]));
        }
        List<String> known = ANSWERS.get(key);
        if (known != null) return known;
        List<String> words = new CommandWords(command, isPlayer).words(method, typed);
        ANSWERS.put(key, words);
        return words;
    }

    private List<String> words(String method, String[] typed) {
        for (Class<?> owner = self; owner != null && owner != Object.class; owner = owner.getSuperclass()) {
            for (MethodNode m : methods(owner)) {
                if (!m.name.equals(method) || !m.desc.endsWith("[Ljava/lang/String;)V") || (m.access & Opcodes.ACC_BRIDGE) != 0 || m.instructions.size() == 0) continue;
                Type[] params = Type.getArgumentTypes(m.desc);
                for (int length = typed.length; length <= typed.length + WORDS_AFTER; length++) {
                    Object[] args = new Object[length];
                    System.arraycopy(typed, 0, args, 0, typed.length - 1);
                    args[typed.length - 1] = WANTED;
                    List<Val> values = new ArrayList<>();
                    if ((m.access & Opcodes.ACC_STATIC) == 0) values.add(UNKNOWN);
                    for (int i = 0; i < params.length - 1; i++) values.add(unknown(params[i]));
                    values.add(new Val(1, Arrays.asList(args)));
                    steps = 0;
                    walk(owner, m, values, 0, new Path());
                }
                List<String> out = new ArrayList<>();
                List<String> mistaken = new ArrayList<>();
                for (String word : compared) {
                    if (refused.contains(word) && !accepted.contains(word)) continue;
                    (astray.contains(word) && !good.contains(word) ? mistaken : out).add(word);
                }
                if (out.isEmpty()) out = mistaken;
                return List.copyOf(out);
            }
        }
        return List.of();
    }

    // ------------------------------------------------------------------ the walk

    /** The way ended (or came to a place walked before that did): its words, back to the start of the command, are judged. */
    private void judge(Path end, boolean mistaken) {
        ArrayDeque<Path> open = new ArrayDeque<>(List.of(end));
        while (!open.isEmpty()) {
            Path path = open.pop();
            if (mistaken ? path.astray : path.good) continue;
            if (mistaken) path.astray = true;
            else path.good = true;
            (mistaken ? astray : good).addAll(path.words);
            open.addAll(path.from);
        }
    }

    /** @param from the way that leads here; a method the command calls ({@code depth} above 0) adds its words to its caller's */
    private void walk(Class<?> owner, MethodNode m, List<Val> arguments, int depth, Path from) {
        Frame<Val> first = new Frame<>(m.maxLocals, m.maxStack);
        int slot = 0;
        for (Val v : arguments) {
            first.setLocal(slot++, v);
            if (v.size == 2) first.setLocal(slot++, UNKNOWN);
        }
        while (slot < m.maxLocals) first.setLocal(slot++, UNKNOWN);
        AbstractInsnNode[] insns = m.instructions.toArray();
        ArrayDeque<State> open = new ArrayDeque<>();
        Map<List<Object>, Path> seen = new HashMap<>();
        Reader reader = new Reader(owner, depth);
        open.push(new State(0, first, null, from));
        while (!open.isEmpty()) {
            State state = open.pop();
            // one way through is enough to know that a word is taken
            if (state.chosen != null && (depth > 0 ? accepted : good).contains(state.chosen)) continue;
            Path path = state.path;
            Frame<Val> frame = state.frame;
            int at = state.at;
            boolean dead = false;
            while (true) {
                if (++steps > MAX_STEPS) return;
                AbstractInsnNode insn = insns[at];
                reader.path = path;
                if (insn instanceof LabelNode) {
                    Path before = seen.putIfAbsent(key(at, frame, state.chosen, path), path);
                    if (before != null) {
                        dead = true; // walked already, and judged there
                        if (before != path) {
                            before.from.add(path);
                            if (before.good) judge(path, false);
                            if (before.astray) judge(path, true);
                        }
                        break;
                    }
                }
                if (insn.getOpcode() < 0) {
                    at++;
                    continue;
                }
                int opcode = insn.getOpcode();
                if (insn instanceof JumpInsnNode jump) {
                    int target = m.instructions.indexOf(jump.label);
                    if (opcode == Opcodes.GOTO) {
                        at = target;
                        continue;
                    }
                    Val top = frame.getStack(frame.getStackSize() - 1);
                    Object below = frame.getStackSize() > 1 ? frame.getStack(frame.getStackSize() - 2).known : null;
                    if (!execute(frame, insn, reader)) return;
                    if (top.known instanceof Same same && (opcode == Opcodes.IFEQ || opcode == Opcodes.IFNE)) {
                        Frame<Val> taken = new Frame<>(frame);
                        choose(taken, same.word);
                        Path with = depth > 0 ? path : path.fork();
                        with.words.add(same.word);
                        open.push(new State(opcode == Opcodes.IFNE ? target : at + 1, taken, same.word, with));
                        if (depth == 0) path = path.fork();
                        at = opcode == Opcodes.IFNE ? at + 1 : target;
                        continue;
                    }
                    Boolean jumps = jumps(opcode, below, top.known);
                    if (jumps == null) {
                        open.push(new State(target, new Frame<>(frame), state.chosen, depth > 0 ? path : path.fork()));
                        if (depth == 0) path = path.fork();
                    }
                    at = jumps != null && jumps ? target : at + 1;
                    continue;
                }
                if (insn instanceof LookupSwitchInsnNode || insn instanceof TableSwitchInsnNode) {
                    Object on = frame.getStack(frame.getStackSize() - 1).known;
                    if (!execute(frame, insn, reader)) return;
                    List<LabelNode> labels;
                    LabelNode otherwise;
                    LabelNode exact = null;
                    if (insn instanceof LookupSwitchInsnNode s) {
                        labels = s.labels;
                        otherwise = s.dflt;
                        int i = on instanceof Integer n ? s.keys.indexOf(n) : -1;
                        if (i >= 0) exact = labels.get(i);
                    } else {
                        TableSwitchInsnNode s = (TableSwitchInsnNode) insn;
                        labels = s.labels;
                        otherwise = s.dflt;
                        if (on instanceof Integer n && n >= s.min && n <= s.max) exact = labels.get(n - s.min);
                    }
                    if (!(on instanceof Integer)) {
                        // pushed last to first: the words come out in the order of the code
                        for (int i = labels.size() - 1; i >= 0; i--) {
                            open.push(new State(m.instructions.indexOf(labels.get(i)), new Frame<>(frame), state.chosen, depth > 0 ? path : path.fork()));
                        }
                        if (depth == 0) path = path.fork();
                    }
                    at = m.instructions.indexOf(exact != null ? exact : otherwise);
                    continue;
                }
                if (opcode >= Opcodes.IRETURN && opcode <= Opcodes.RETURN || opcode == Opcodes.ATHROW) break;
                if (insn instanceof MethodInsnNode call && (call.name.startsWith("parse") || call.name.equals("valueOf")) && call.desc.contains("Ljava/lang/String;")) {
                    // text that is no number or constant: the command may go on in its handler
                    for (TryCatchBlockNode block : m.tryCatchBlocks) {
                        if (m.instructions.indexOf(block.start) > at || m.instructions.indexOf(block.end) <= at) continue;
                        Frame<Val> caught = new Frame<>(frame);
                        caught.clearStack();
                        caught.push(UNKNOWN);
                        open.push(new State(m.instructions.indexOf(block.handler), caught, state.chosen, depth > 0 ? path : path.fork()));
                    }
                    if (depth == 0) path = path.fork();
                    reader.path = path;
                }
                Val array = null;
                List<Object> written = null;
                int size = frame.getStackSize();
                if (opcode == Opcodes.AASTORE) {
                    array = frame.getStack(size - 3);
                    written = stored(array.known, frame.getStack(size - 2).known, frame.getStack(size - 1).known);
                } else if (insn instanceof MethodInsnNode call && call.owner.equals("java/lang/System") && call.name.equals("arraycopy")) {
                    array = frame.getStack(size - 3);
                    written = copied(frame.getStack(size - 5).known, frame.getStack(size - 4).known, array.known, frame.getStack(size - 2).known,
                            frame.getStack(size - 1).known);
                }
                reader.dead = false;
                if (!execute(frame, insn, reader)) return;
                if (reader.dead) {
                    dead = true;
                    if (state.chosen != null) refused.add(state.chosen);
                    break;
                }
                if (array != null && array.known != null) replace(frame, array.known, written);
                at++;
            }
            if (dead) continue;
            if (state.chosen != null) accepted.add(state.chosen);
            if (depth == 0) judge(path, path.mistaken());
        }
    }

    private static boolean execute(Frame<Val> frame, AbstractInsnNode insn, Reader reader) {
        try {
            frame.execute(insn, reader);
            return true;
        } catch (AnalyzerException | RuntimeException e) {
            return false; // code the walk can not follow: what was found so far stays
        }
    }

    private static List<Object> key(int at, Frame<Val> frame, String chosen, Path path) {
        List<Object> key = new ArrayList<>(frame.getLocals() + frame.getStackSize() + 4);
        key.add(at);
        key.add(chosen);
        key.add(path.nameAsked);
        key.add(path.nameMatched);
        for (int i = 0; i < frame.getLocals(); i++) key.add(frame.getLocal(i).known);
        for (int i = 0; i < frame.getStackSize(); i++) key.add(frame.getStack(i).known);
        return key;
    }

    /** Whether the jump is taken, or null when that is unknown. {@code a} lies below {@code b}. */
    private static Boolean jumps(int opcode, Object a, Object b) {
        if (opcode == Opcodes.IFNULL || opcode == Opcodes.IFNONNULL) {
            if (b == null) return null;
            return (b == NOBODY) == (opcode == Opcodes.IFNULL);
        }
        if (!(b instanceof Integer y)) return null;
        if (opcode >= Opcodes.IFEQ && opcode <= Opcodes.IFLE) return compare(opcode - Opcodes.IFEQ, y, 0);
        if (opcode >= Opcodes.IF_ICMPEQ && opcode <= Opcodes.IF_ICMPLE && a instanceof Integer x) return compare(opcode - Opcodes.IF_ICMPEQ, x, y);
        return null;
    }

    private static boolean compare(int how, int x, int y) {
        return switch (how) {
            case 0 -> x == y;
            case 1 -> x != y;
            case 2 -> x < y;
            case 3 -> x >= y;
            case 4 -> x > y;
            default -> x <= y;
        };
    }

    // ------------------------------------------------------------------ arrays

    private static List<Object> stored(Object array, Object index, Object value) {
        if (!(array instanceof List<?> list) || !(index instanceof Integer i) || i < 0 || i >= list.size()) return null;
        List<Object> out = new ArrayList<>(list);
        out.set(i, value);
        return out;
    }

    private static List<Object> copied(Object from, Object fromAt, Object to, Object toAt, Object count) {
        if (!(from instanceof List<?> source) || !(to instanceof List<?> target) || !(fromAt instanceof Integer f) || !(toAt instanceof Integer t)
                || !(count instanceof Integer n) || f < 0 || t < 0 || n < 0 || f + n > source.size() || t + n > target.size()) return null;
        List<Object> out = new ArrayList<>(target);
        for (int i = 0; i < n; i++) out.set(t + i, source.get(f + i));
        return out;
    }

    /** An array was written to: every place that holds it sees the new contents (unknown ones for null). */
    private static void replace(Frame<Val> frame, Object array, List<Object> now) {
        Val value = new Val(1, now);
        for (int i = 0; i < frame.getLocals(); i++) if (frame.getLocal(i).known == array) frame.setLocal(i, value);
        for (int i = 0; i < frame.getStackSize(); i++) if (frame.getStack(i).known == array) frame.setStack(i, value);
    }

    /** From here on the wanted word is this one. */
    private static void choose(Frame<Val> frame, String word) {
        for (int i = 0; i < frame.getLocals(); i++) frame.setLocal(i, chosen(frame.getLocal(i), word));
        for (int i = 0; i < frame.getStackSize(); i++) frame.setStack(i, chosen(frame.getStack(i), word));
    }

    private static Val chosen(Val v, String word) {
        if (v.known == WANTED) return new Val(1, word);
        if (v.known instanceof List<?> list && list.contains(WANTED)) {
            List<Object> out = new ArrayList<>(list);
            out.replaceAll(o -> o == WANTED ? word : o);
            return new Val(1, out);
        }
        return v;
    }

    // ------------------------------------------------------------------ what the instructions answer

    private static Val unknown(Type type) {
        return type.getSize() == 2 ? UNKNOWN_WIDE : UNKNOWN;
    }

    private static Val number(int value) {
        return new Val(1, value);
    }

    private boolean offer(String word) {
        if (word.isEmpty() || word.length() > 64 || word.chars().anyMatch(Character::isWhitespace)) return false;
        compared.add(word);
        return true;
    }

    private final class Reader extends Interpreter<Val> {
        private final Class<?> owner;
        private final int depth;
        /** The command fails here. */
        private boolean dead;
        /** The way being walked. */
        private Path path;

        Reader(Class<?> owner, int depth) {
            super(Opcodes.ASM9);
            this.owner = owner;
            this.depth = depth;
        }

        @Override
        public Val newValue(Type type) {
            return type == null ? UNKNOWN : type == Type.VOID_TYPE ? null : unknown(type);
        }

        @Override
        public Val newOperation(AbstractInsnNode insn) {
            int opcode = insn.getOpcode();
            if (opcode >= Opcodes.ICONST_M1 && opcode <= Opcodes.ICONST_5) return number(opcode - Opcodes.ICONST_0);
            if (opcode == Opcodes.BIPUSH || opcode == Opcodes.SIPUSH) return number(((IntInsnNode) insn).operand);
            if (insn instanceof LdcInsnNode ldc) {
                if (ldc.cst instanceof String || ldc.cst instanceof Integer) return new Val(1, ldc.cst);
                return ldc.cst instanceof Long || ldc.cst instanceof Double ? UNKNOWN_WIDE : UNKNOWN;
            }
            if (opcode == Opcodes.LCONST_0 || opcode == Opcodes.LCONST_1 || opcode == Opcodes.DCONST_0 || opcode == Opcodes.DCONST_1) return UNKNOWN_WIDE;
            if (insn instanceof org.objectweb.asm.tree.FieldInsnNode field) return unknown(Type.getType(field.desc));
            return UNKNOWN;
        }

        @Override
        public Val copyOperation(AbstractInsnNode insn, Val value) {
            return value;
        }

        @Override
        public Val unaryOperation(AbstractInsnNode insn, Val value) {
            switch (insn.getOpcode()) {
                case Opcodes.IINC:
                    return value.known instanceof Integer n && Math.abs(n) < MAX_COUNT ? number(n + ((IincInsnNode) insn).incr) : UNKNOWN;
                case Opcodes.ARRAYLENGTH:
                    return value.known instanceof List<?> list ? number(list.size()) : UNKNOWN;
                case Opcodes.CHECKCAST:
                    return value;
                case Opcodes.ANEWARRAY:
                    return value.known instanceof Integer n && n >= 0 && n <= MAX_COUNT ? new Val(1, new ArrayList<>(Collections.nCopies(n, null))) : UNKNOWN;
                case Opcodes.GETFIELD:
                    if (value.known == NOBODY) dead = true;
                    return unknown(Type.getType(((org.objectweb.asm.tree.FieldInsnNode) insn).desc));
                case Opcodes.LNEG, Opcodes.DNEG, Opcodes.I2L, Opcodes.I2D, Opcodes.L2D, Opcodes.F2L, Opcodes.F2D, Opcodes.D2L:
                    return UNKNOWN_WIDE;
                default:
                    return UNKNOWN;
            }
        }

        @Override
        public Val binaryOperation(AbstractInsnNode insn, Val a, Val b) {
            int opcode = insn.getOpcode();
            if (opcode == Opcodes.AALOAD) {
                if (!(a.known instanceof List<?> list) || !(b.known instanceof Integer i)) return UNKNOWN;
                if (i >= 0 && i < list.size()) return new Val(1, list.get(i));
                dead = true;
                return UNKNOWN;
            }
            if ((opcode == Opcodes.IADD || opcode == Opcodes.ISUB) && a.known instanceof Integer x && b.known instanceof Integer y) {
                int sum = opcode == Opcodes.IADD ? x + y : x - y;
                return Math.abs(sum) <= MAX_COUNT ? number(sum) : UNKNOWN;
            }
            return switch (opcode) {
                case Opcodes.LALOAD, Opcodes.DALOAD, Opcodes.LADD, Opcodes.DADD, Opcodes.LSUB, Opcodes.DSUB, Opcodes.LMUL, Opcodes.DMUL, Opcodes.LDIV,
                        Opcodes.DDIV, Opcodes.LREM, Opcodes.DREM, Opcodes.LSHL, Opcodes.LSHR, Opcodes.LUSHR, Opcodes.LAND, Opcodes.LOR, Opcodes.LXOR -> UNKNOWN_WIDE;
                default -> UNKNOWN;
            };
        }

        @Override
        public Val ternaryOperation(AbstractInsnNode insn, Val a, Val b, Val c) {
            return null;
        }

        @Override
        public Val naryOperation(AbstractInsnNode insn, List<? extends Val> values) {
            if (!(insn instanceof MethodInsnNode call)) {
                return insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode d ? newValue(Type.getReturnType(d.desc)) : UNKNOWN;
            }
            for (Val v : values) if (v.known == NOBODY) dead = true;
            Type returns = Type.getReturnType(call.desc);
            Val answer = unknown(returns);
            if (call.owner.equals("java/lang/String")) return string(call, values, answer);
            if (call.owner.equals("java/util/Arrays") && !values.isEmpty() && values.get(0).known() instanceof List<?> list) return array(call, list, values, answer);
            boolean wanted = false;
            boolean inArray = false;
            for (Val v : values) {
                wanted |= v.known == WANTED;
                inArray |= v.known instanceof List<?> list && list.contains(WANTED);
            }
            if (returns.getSort() == Type.OBJECT && isPlayerClass(returns.getInternalName())) {
                Type[] params = Type.getArgumentTypes(call.desc);
                int receiver = values.size() - params.length;
                for (int i = 0; i < params.length; i++) {
                    if (!params[i].getInternalName().equals("java/lang/String")) continue;
                    Object name = values.get(receiver + i).known();
                    if (name == WANTED) ask(PLAYER);
                    else if (name instanceof String s && !isPlayer.test(s)) return new Val(1, NOBODY);
                    else if (name instanceof String) path.nameMatched = true;
                    return answer;
                }
            }
            if (!wanted && !inArray) return answer;
            if (wanted && (returns.getSort() == Type.BOOLEAN || returns.getClassName().equals("java.lang.Boolean"))
                    && (call.name.equals("parseBoolean") || call.name.equals("valueOf"))) {
                ask("true");
                ask("false");
                return answer;
            }
            if (wanted && call.getOpcode() == Opcodes.INVOKESTATIC && call.name.equals("valueOf") && call.desc.equals("(Ljava/lang/String;)L" + call.owner + ";")) {
                constants(call.owner);
                return answer;
            }
            if (depth < MAX_DEPTH) into(call, values);
            return answer;
        }

        @Override
        public void returnOperation(AbstractInsnNode insn, Val value, Val expected) {}

        @Override
        public Val merge(Val a, Val b) {
            return a.equals(b) ? a : a.size == 2 ? UNKNOWN_WIDE : UNKNOWN;
        }

        private Val string(MethodInsnNode call, List<? extends Val> values, Val answer) {
            Object text = values.isEmpty() || call.getOpcode() == Opcodes.INVOKESTATIC ? null : values.get(0).known();
            if (values.size() == 2 && (call.name.equals("equals") || call.name.equals("equalsIgnoreCase"))) {
                Object other = values.get(1).known();
                if (text instanceof String a && other instanceof String b) {
                    boolean same = call.name.equals("equals") ? a.equals(b) : a.equalsIgnoreCase(b);
                    if (isPlayer.test(a) || isPlayer.test(b)) {
                        path.nameAsked = true;
                        path.nameMatched |= same;
                    }
                    return number(same ? 1 : 0);
                }
                String word = text == WANTED && other instanceof String b ? b : other == WANTED && text instanceof String a ? a : null;
                if (word == null) return answer;
                offer(word);
                return new Val(1, new Same(word));
            }
            switch (call.name) {
                case "toLowerCase", "toUpperCase", "trim", "intern", "toString":
                    if (text == WANTED) return values.get(0);
                    if (text instanceof String s) {
                        return new Val(1, switch (call.name) {
                            case "toLowerCase" -> s.toLowerCase(Locale.ROOT);
                            case "toUpperCase" -> s.toUpperCase(Locale.ROOT);
                            case "trim" -> s.trim();
                            default -> s;
                        });
                    }
                    return answer;
                case "hashCode":
                    if (!(text instanceof String s)) return answer;
                    if (isPlayer.test(s)) path.nameAsked = true; // a switch over strings
                    return number(s.hashCode());
                case "length":
                    return text instanceof String s ? number(s.length()) : answer;
                case "isEmpty":
                    return text instanceof String s ? number(s.isEmpty() ? 1 : 0) : answer;
                default:
                    return answer;
            }
        }

        private Val array(MethodInsnNode call, List<?> list, List<? extends Val> values, Val answer) {
            int from = 0;
            Object to = null;
            if (call.name.equals("copyOf")) to = values.get(1).known();
            else if (call.name.equals("copyOfRange") && values.get(1).known() instanceof Integer f) {
                from = f;
                to = values.get(2).known();
            }
            if (!(to instanceof Integer end) || from < 0 || from > list.size() || end < from || end - from > MAX_COUNT * 2) return answer;
            List<Object> out = new ArrayList<>();
            for (int i = from; i < end; i++) out.add(i < list.size() ? list.get(i) : null);
            return new Val(1, out);
        }

        /** A word asked for on every way that goes on from here. */
        private void ask(String word) {
            if (offer(word)) path.words.add(word);
        }

        /** The mod's own method the typed words are handed to asks for them in the command's place. */
        private void into(MethodInsnNode call, List<? extends Val> values) {
            if (call.name.equals("<init>") || call.owner.startsWith("java/") || call.owner.startsWith("legacyconnector")
                    || call.owner.startsWith("net/minecraft/") || call.owner.startsWith("[")) return;
            Class<?> at = type(call.owner);
            if (at == null) return;
            if (call.getOpcode() == Opcodes.INVOKEVIRTUAL && at.isAssignableFrom(self)) at = self;
            for (Class<?> c = at; c != null && c != Object.class; c = c.getSuperclass()) {
                for (MethodNode m : methods(c)) {
                    if (!m.name.equals(call.name) || !m.desc.equals(call.desc) || m.instructions.size() == 0) continue;
                    walk(c, m, new ArrayList<>(values), depth + 1, path);
                    return;
                }
            }
        }

        private void constants(String type) {
            Class<?> c = type(type);
            if (c == null || !c.isEnum()) return;
            try {
                for (Object constant : c.getEnumConstants()) ask(((Enum<?>) constant).name());
            } catch (RuntimeException | LinkageError e) {
                // the enum can not be read now
            }
        }

        private Class<?> type(String name) {
            try {
                return Class.forName(name.replace('/', '.'), false, owner.getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                return null;
            }
        }
    }

    private static boolean isPlayerClass(String name) {
        return name.contains("/net/minecraft/") && name.substring(name.lastIndexOf('/') + 1).startsWith("EntityPlayer");
    }

    private List<MethodNode> methods(Class<?> type) {
        return code.computeIfAbsent(type, t -> {
            try (InputStream in = t.getResourceAsStream("/" + t.getName().replace('.', '/') + ".class")) {
                if (in == null) return List.of();
                ClassNode node = new ClassNode();
                new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                return node.methods;
            } catch (IOException | RuntimeException e) {
                return List.of(); // unreadable class bytes: no words
            }
        });
    }
}
