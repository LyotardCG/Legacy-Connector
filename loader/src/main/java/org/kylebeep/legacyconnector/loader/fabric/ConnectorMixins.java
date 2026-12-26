package org.kylebeep.legacyconnector.loader.fabric;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.ParameterNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * What Sinytra Connector's mixin step cannot take, off a translated mixin class:
 * <ul>
 * <li>{@code remap = false}: Connector maps such strings itself and loses the ones it does not know; the names are final here.</li>
 * <li>An injector with an injection point class of the mod's own ({@code @At("my.mod.BeforeFoo")}): Connector asks Mixin for the point while mods are still
 * being located, when no mod class can be loaded, and stops the whole launch.</li>
 * <li>An injector whose place 1.21.1 does not have: the method is there, but neither Mojang's nor NeoForge's code of it makes the call, field access or
 * construction the {@code @At} names. It would do nothing in the game either; Connector counts it as a failing mixin and stops the first start with a list
 * (its mixin safeguard).</li>
 * <li>A {@code @ModifyVariable} that names its local by its type alone, where the method has no local of that type any more, and a constant of a method that is
 * gone which no method of the class holds: Mixin or the adapter ends in an error whatever {@code require} says.</li>
 * <li>A place that only Mojang's code still has: finding what NeoForge's patch made of it is what Connector's adapter is for, so the injector stays. It is
 * marked as not required, because where the adapter finds nothing the mod goes without that one injection instead of the game without its start; the report names
 * it. A redirect among them loses the parameters it never reads.</li>
 * <li>Among those, the kinds the adapter ends in an error on ({@link #adapterStops}) are taken off: the error leaves the whole mod out.</li>
 * <li>An injector into a method the class itself does not have in 1.21.1 (it inherits it, or it is gone): the adapter counts it as failed. Nothing would be
 * injected either way, so it is not required.</li>
 * <li>A place that NeoForge's code has: the adapter gives up on a few of them all the same. They are marked as not required too; Mixin still applies them.</li>
 * <li>Handlers whose local variable table lacks parameters (compiled without it, or parameters the translation added): the adapter counts by that table.</li>
 * </ul>
 */
final class ConnectorMixins {
    private static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String ARGUMENT = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    private static final String ARGUMENTS = "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;";
    private static final String VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String CONSTANTS = "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;";
    private static final String SURROGATE = "Lorg/spongepowered/asm/mixin/injection/Surrogate;";
    private static final String WRAP = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";
    private static final String OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";
    /** Packages a dedicated server does not have. */
    private static final List<String> CLIENT = List.of("net/minecraft/client/", "com/mojang/blaze3d/", "net/neoforged/neoforge/client/");
    private static final Pattern METHOD = Pattern.compile("^(?:L([^;*]+);)?([A-Za-z0-9_$<>]+)(\\(.*)?$");
    private static final Pattern MEMBER = Pattern.compile("^(?:L([^;*]+);)?([A-Za-z0-9_$<>]+)(\\([^*]*|:[^*]+)?$");
    /** Mixin's other way to write the owner: {@code java/util/List.isEmpty()Z}. */
    private static final Pattern DOTTED = Pattern.compile("^([A-Za-z0-9_$/]+)\\.([A-Za-z0-9_$<>]+[(:])");
    private static final Pattern CONSTRUCTION = Pattern.compile("^(\\([^)]*\\))L([A-Za-z0-9_$/]+);$");
    private static final Pattern CLASS = Pattern.compile("^(?:L([A-Za-z0-9_$/]+);|([A-Za-z0-9_$/]+))$");

    private ConnectorMixins() {}

    static byte[] fit(byte[] data, Set<String> own, GameCode game, List<String> notes) {
        String raw = new String(data, StandardCharsets.ISO_8859_1);
        if (!raw.contains("Lorg/spongepowered/asm/mixin/") && !raw.contains("Lcom/llamalad7/mixinextras/")) return data;
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, ClassReader.EXPAND_FRAMES);
        int[] removed = {0};
        dropRemap(node.visibleAnnotations, removed);
        dropRemap(node.invisibleAnnotations, removed);
        for (var f : node.fields) {
            dropRemap(f.visibleAnnotations, removed);
            dropRemap(f.invisibleAnnotations, removed);
        }
        List<String> targets = targets(node);
        Set<String> dropped = new HashSet<>();
        for (MethodNode m : node.methods) {
            dropRemap(m.visibleAnnotations, removed);
            dropRemap(m.invisibleAnnotations, removed);
            if (m.visibleAnnotations == null) continue;
            List<AnnotationNode> out = new ArrayList<>();
            for (AnnotationNode a : m.visibleAnnotations) {
                if (!FabricNames.mixinAnnotation(a.desc)) continue;
                boolean ownPoint = ownPoint(a, own);
                Fit fit = ownPoint || !game.known() ? Fit.UNKNOWN : fitOf(a, a.desc.equals(VARIABLE) ? Type.getArgumentTypes(m.desc) : null, targets, game);
                if (fit == Fit.UNKNOWN && !ownPoint && methodGone(a, targets, game) && !Integer.valueOf(0).equals(value(a, "require"))) {
                    set(a, "require", 0);
                    removed[0]++;
                    notes.add("Mixin " + node.name + "." + m.name + ": not required, 1.21.1's class has no method " + list(value(a, "method")) + " of its own");
                }
                // Mixin applies it whatever Connector's adapter thinks of it, whose doubts must not stop the start (not with captured variables: they can differ)
                if (fit == Fit.HERE && value(a, "locals") == null && !Integer.valueOf(0).equals(value(a, "require"))) {
                    set(a, "require", 0);
                    removed[0]++;
                }
                boolean noLocal = !ownPoint && a.desc.equals(VARIABLE) && localGone(a, Type.getArgumentTypes(m.desc), targets, game);
                boolean stops = noLocal || fit == Fit.MOVED && (adapterStops(a, targets, game) || sugar(m, a)) || constantGone(a, targets, game)
                        || !ownPoint && constantOfGoneMethod(a, targets, game);
                if (fit == Fit.MOVED && !stops) {
                    set(a, "require", 0);
                    dropUnread(node, m, a);
                    removed[0]++;
                    notes.add("Mixin " + node.name + "." + m.name + ": NeoForge's code does not have its place, " + placeName(a)
                            + "; it has no effect when Sinytra Connector finds no other");
                }
                if (!ownPoint && !stops && fit != Fit.NOWHERE) continue;
                out.add(a);
                notes.add("Mixin " + node.name + "." + m.name + ": injection dropped, " + (ownPoint
                        ? "its injection point is a class of the mod, which Sinytra Connector cannot load while it adapts mixins"
                        : noLocal ? "1.21.1's method has no local variable of type " + Type.getArgumentTypes(m.desc)[0].getClassName() + ", " + placeName(a)
                        : stops ? "NeoForge's code does this in another way, which Sinytra Connector cannot follow, " + placeName(a)
                        : "nothing in 1.21.1 matches " + placeName(a)));
            }
            if (out.isEmpty()) continue;
            removed[0]++;
            m.visibleAnnotations.removeAll(out);
            if (m.visibleAnnotations.stream().anyMatch(a -> FabricNames.mixinAnnotation(a.desc))) continue;
            dropped.add(m.name);
            // a plain method of a mixin now: it may not be static and visible, and nothing fills annotated parameters (@Local, @Share)
            m.access = m.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
            m.visibleParameterAnnotations = null;
            m.invisibleParameterAnnotations = null;
        }
        // the other signatures of a handler that is gone
        for (MethodNode m : node.methods) if (dropped.contains(m.name) && !has(m, SURROGATE) && m.visibleAnnotations != null
                && m.visibleAnnotations.stream().anyMatch(a -> FabricNames.mixinAnnotation(a.desc))) dropped.remove(m.name);
        if (!dropped.isEmpty()) node.methods.removeIf(m -> dropped.contains(m.name) && has(m, SURROGATE));
        for (MethodNode m : node.methods) {
            if (m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> FabricNames.mixinAnnotation(a.desc)) && nameParameters(node, m)) removed[0]++;
        }
        if (removed[0] == 0) return data;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    /**
     * Whether Connector's adapter ends in an error on a place only Mojang's code has, which leaves the whole mod out: a changed argument of a yes-or-no call
     * (NeoForge asks such questions through another call or a type check, and the adapter makes a redirect of the injector without the parameters one has),
     * an injection that captures local variables, when another method of the class has the place now (the adapter moves the injection there and counts past the
     * handler's variables), the breathing part of an entity's tick, which it looks for in a NeoForge method under a name that is not there, and
     * the use animation of a blocking item, for which it hands the animation's handler a yes or no, and two places it sends to a class of the old Forge: whether the item in use is a shield, and the entry a key mapping makes in the table of keys. Mixin
     * stops the game when it does not find a class that a mixin names.
     */
    private static boolean adapterStops(AnnotationNode injector, List<String> targets, GameCode game) {
        boolean argument = injector.desc.equals(ARGUMENT) || injector.desc.equals(ARGUMENTS);
        for (Object at : list(value(injector, "at"))) {
            if (!(at instanceof AnnotationNode a) || !(value(a, "target") instanceof String target)) continue;
            if (argument && target.endsWith(")Z")) return true;
            if (value(injector, "locals") instanceof String[] capture && !capture[1].equals("NO_CAPTURE")) {
                for (String owner : targets) {
                    ClassNode host = game.host(owner);
                    if (host != null) for (MethodNode code : host.methods) if (Boolean.TRUE.equals(place(a, null, null, code))) return true;
                }
            }
            String methods = String.valueOf(value(injector, "method"));
            if (target.contains("isEyeInFluid(") && methods.contains("baseTick")) return true;
            if (target.contains("getUseAnimation(") && methods.contains("isBlocking")) return true;
            if (injector.desc.equals(WRAP) && target.contains("ItemStack;is(Lnet/minecraft/world/item/Item;)Z") && methods.contains("hurtCurrentlyUsedShield")) return true;
            if (injector.desc.equals(REDIRECT) && target.contains("java/util/Map;put(") && methods.contains("resetMapping")
                    && targets.contains("net/minecraft/client/KeyMapping")) return true;
        }
        return false;
    }

    /**
     * Whether the injector wraps or redirects a call and its handler takes marked parameters ({@code @Local}, {@code @Share}). For a call with other parameters the
     * adapter adds some and removes some, and counts the marks wrong: the class cannot be written, which leaves the whole mod out.
     */
    private static boolean sugar(MethodNode handler, AnnotationNode injector) {
        if (!injector.desc.equals(WRAP) && !injector.desc.equals(REDIRECT) || handler.invisibleParameterAnnotations == null) return false;
        for (Object at : list(value(injector, "at"))) {
            if (at instanceof AnnotationNode a && value(a, "target") instanceof String target && target.contains("(") && !target.contains("()")) return true;
        }
        return false;
    }

    /** Whether the injector names its place by a constant alone and NeoForge's code no longer has it: the adapter expects an {@code @At} and ends in an error. */
    private static boolean constantGone(AnnotationNode injector, List<String> targets, GameCode game) {
        if (!game.known() || injector.desc.equals(CONSTANTS) || !list(value(injector, "at")).isEmpty()) return false;
        List<?> constants = list(value(injector, "constant"));
        if (constants.isEmpty()) return false;
        for (Object one : constants) {
            if (!(one instanceof AnnotationNode c) || c.values == null) return false;
            Object type = value(c, "classValue"), wanted = null;
            for (String key : List.of("floatValue", "doubleValue", "longValue", "intValue", "stringValue")) if (value(c, key) != null) wanted = value(c, key);
            if (!(type instanceof Type) && (wanted == null || wanted.equals(0))) return false;
            for (Object selector : list(value(injector, "method"))) {
                Matcher m = METHOD.matcher(String.valueOf(selector));
                if (!m.matches()) return false;
                for (String owner : m.group(1) != null ? List.of(m.group(1)) : targets) {
                    ClassNode host = game.host(owner);
                    if (host == null) return false;
                    for (MethodNode code : host.methods) {
                        if (!code.name.equals(m.group(2)) || m.group(3) != null && !code.desc.equals(m.group(3))) continue;
                        for (AbstractInsnNode in : code.instructions) {
                            if (type instanceof Type t ? in.getOpcode() == Opcodes.INSTANCEOF && ((TypeInsnNode) in).desc.equals(t.getInternalName())
                                    : wanted.equals(pushed(in))) return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    /**
     * Whether an injector into a method that is gone changes a constant no method of the class holds: there is nothing Sinytra Connector's adapter can move it
     * to, and what it moves it to all the same does not take the handler.
     */
    private static boolean constantOfGoneMethod(AnnotationNode injector, List<String> targets, GameCode game) {
        if (!methodGone(injector, targets, game)) return false;
        for (Object at : list(value(injector, "at"))) {
            if (!(at instanceof AnnotationNode a) || !"CONSTANT".equals(value(a, "value"))) return false;
            Object wanted = constant(list(value(a, "args")));
            if (wanted == null) return false;
            for (Object selector : list(value(injector, "method"))) {
                Matcher m = METHOD.matcher(String.valueOf(selector));
                for (String owner : m.matches() && m.group(1) != null ? List.of(m.group(1)) : targets) {
                    ClassNode host = game.host(owner);
                    if (host == null) return false;
                    for (MethodNode code : host.methods) for (AbstractInsnNode in : code.instructions) if (wanted.equals(pushed(in))) return false;
                }
            }
        }
        return true;
    }

    /**
     * Whether a {@code @ModifyVariable} that picks its local by the handler's type alone finds none in any method it names. Told by the local variable tables of
     * the game's code, so nothing is said where one is missing.
     */
    private static boolean localGone(AnnotationNode injector, Type[] handler, List<String> targets, GameCode game) {
        List<?> methods = list(value(injector, "method"));
        if (!game.known() || handler.length == 0 || methods.isEmpty() || value(injector, "index") != null || value(injector, "name") != null
                || value(injector, "ordinal") != null || Boolean.TRUE.equals(value(injector, "print"))) return false;
        boolean arguments = Boolean.TRUE.equals(value(injector, "argsOnly")), found = false;
        for (Object selector : methods) {
            Matcher m = METHOD.matcher(String.valueOf(selector));
            if (!m.matches()) return false;
            for (String owner : m.group(1) != null ? List.of(m.group(1)) : targets) {
                ClassNode host = game.host(owner);
                if (host == null) return false;
                for (MethodNode code : host.methods) {
                    if (!code.name.equals(m.group(2)) || m.group(3) != null && !code.desc.equals(m.group(3))) continue;
                    found = true;
                    if (List.of(Type.getArgumentTypes(code.desc)).contains(handler[0])) return false;
                    if (arguments) continue;
                    if (code.localVariables == null || code.localVariables.isEmpty()) return false;
                    if (code.localVariables.stream().anyMatch(v -> v.desc.equals(handler[0].getDescriptor()) && !v.name.equals("this"))) return false;
                    // a variable the compiler made (the iterator of a loop) is in no table: of its type nothing is known
                    for (AbstractInsnNode in : code.instructions) {
                        if (in.getOpcode() == handler[0].getOpcode(Opcodes.ISTORE) && !named((VarInsnNode) in, code)) return false;
                    }
                }
            }
        }
        return found;
    }

    /** Whether 1.21.1's class has none of the methods the injector names. */
    private static boolean methodGone(AnnotationNode injector, List<String> targets, GameCode game) {
        List<?> methods = list(value(injector, "method"));
        if (!game.known() || methods.isEmpty() || list(value(injector, "at")).isEmpty()) return false;
        for (Object selector : methods) {
            Matcher m = METHOD.matcher(String.valueOf(selector));
            if (!m.matches()) return false;
            for (String owner : m.group(1) != null ? List.of(m.group(1)) : targets) {
                ClassNode host = game.host(owner);
                if (host == null || host.methods.stream().anyMatch(c -> c.name.equals(m.group(2)) && (m.group(3) == null || c.desc.equals(m.group(3))))) return false;
            }
        }
        return true;
    }

    /**
     * On a dedicated server, the code of a mixin that names classes only the client has. Mixin looks up the class of every call and field in a mixin when it applies
     * it, wherever in the method the call stands, and one that is not there ends the start. Such an injector is taken off, another method only fails when it is called.
     * A mixin whose targets are the client's is never applied and stays as it is.
     */
    static byte[] withoutClientCode(byte[] data, List<String> notes) {
        String raw = new String(data, StandardCharsets.ISO_8859_1);
        if (!raw.contains(MIXIN) || CLIENT.stream().noneMatch(raw::contains)) return data;
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        List<String> targets = targets(node);
        if (targets.isEmpty() || targets.stream().allMatch(ConnectorMixins::client)) return data;
        boolean changed = false;
        for (MethodNode m : new ArrayList<>(node.methods)) {
            String missing = m.name.equals("<init>") || m.name.equals("<clinit>") ? null : clientClass(m);
            if (missing == null) continue;
            changed = true;
            boolean mixes = m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> FabricNames.mixinAnnotation(a.desc));
            if (mixes) notes.add("Mixin " + node.name + "." + m.name + ": taken out on a dedicated server, which does not have " + missing.replace('/', '.'));
            if (has(m, OVERWRITE)) {
                node.methods.remove(m);
                continue;
            }
            m.instructions.clear();
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, "java/lang/NoClassDefFoundError"));
            m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.DUP));
            m.instructions.add(new LdcInsnNode(missing));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/NoClassDefFoundError", "<init>", "(Ljava/lang/String;)V", false));
            m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ATHROW));
            m.maxStack = 3;
            m.tryCatchBlocks.clear();
            m.localVariables = null;
            m.visibleLocalVariableAnnotations = null;
            m.invisibleLocalVariableAnnotations = null;
            if (!mixes) continue;
            m.visibleAnnotations.removeIf(a -> FabricNames.mixinAnnotation(a.desc));
            m.access = m.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
            m.visibleParameterAnnotations = null;
            m.invisibleParameterAnnotations = null;
        }
        if (!changed) return data;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    private static boolean client(String owner) {
        return CLIENT.stream().anyMatch(owner::startsWith);
    }

    private static String clientClass(MethodNode m) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && client(c.owner)) return c.owner;
            if (in instanceof FieldInsnNode f && client(f.owner)) return f.owner;
            if (in instanceof InvokeDynamicInsnNode d) for (Object o : d.bsmArgs) if (o instanceof Handle h && client(h.getOwner())) return h.getOwner();
        }
        return null;
    }

    private static boolean has(MethodNode m, String desc) {
        return m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> a.desc.equals(desc));
    }

    private static List<String> targets(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (List<AnnotationNode> as : java.util.Arrays.asList(node.visibleAnnotations, node.invisibleAnnotations)) {
            if (as == null) continue;
            for (AnnotationNode a : as) {
                if (!a.desc.equals(MIXIN)) continue;
                for (String key : new String[] {"value", "targets"}) for (Object o : list(value(a, key))) {
                    out.add(o instanceof Type t ? t.getInternalName() : String.valueOf(o).replace('.', '/'));
                }
            }
        }
        return out;
    }

    private enum Fit { HERE, UNKNOWN, MOVED, NOWHERE }

    /** Where 1.21.1 has the injector's places: HERE when NeoForge's code has one of them, UNKNOWN when that cannot be told, MOVED when only Mojang's code has them, NOWHERE when neither code does. */
    private static Fit fitOf(AnnotationNode injector, Type[] variable, List<String> targets, GameCode game) {
        List<?> methods = list(value(injector, "method")), ats = list(value(injector, "at"));
        if (methods.isEmpty() || ats.isEmpty()) return Fit.UNKNOWN;
        boolean mojang = false;
        for (Object at : ats) {
            if (!(at instanceof AnnotationNode a) || !a.desc.equals(AT)) return Fit.UNKNOWN;
            boolean looked = false;
            for (Object selector : methods) {
                Matcher m = METHOD.matcher(String.valueOf(selector));
                if (!m.matches()) return Fit.UNKNOWN;
                for (String owner : m.group(1) != null ? List.of(m.group(1)) : targets) {
                    ClassNode clean = game.clean(owner), host = game.host(owner);
                    for (ClassNode c : new ClassNode[] {clean, host}) {
                        if (c == null) return Fit.UNKNOWN;
                        boolean found = false;
                        for (MethodNode code : c.methods) {
                            if (!code.name.equals(m.group(2)) || m.group(3) != null && !code.desc.equals(m.group(3))) continue;
                            found = true;
                            Boolean there = place(a, variable == null || variable.length == 0 ? null : variable[0], value(injector, "ordinal"), code);
                            if (there == null) return Fit.UNKNOWN;
                            if (there && c == host) return Fit.HERE;
                            mojang |= there;
                        }
                        // a method that is not there is not this rule's: Mixin and Connector pass over it
                        if (!found) return Fit.UNKNOWN;
                        looked = true;
                    }
                }
            }
            if (!looked) return Fit.UNKNOWN;
        }
        return mojang ? Fit.MOVED : Fit.NOWHERE;
    }

    /** The injector's first place, for the report. */
    private static String placeName(AnnotationNode injector) {
        if (list(value(injector, "at")).isEmpty()) {
            AnnotationNode constant = (AnnotationNode) list(value(injector, "constant")).get(0);
            return "the constant " + constant.values.get(1) + " in " + list(value(injector, "method")).get(0);
        }
        AnnotationNode at = (AnnotationNode) list(value(injector, "at")).get(0);
        Object target = value(at, "target");
        return (target != null ? target : value(at, "value") + " " + list(value(at, "args"))) + " in " + list(value(injector, "method")).get(0);
    }

    /**
     * Whether the code has the injection point; null when the kind of point or its target is not one this reads.
     *
     * @param variable the type of the local variable the injector changes, null for the other injectors
     * @param which    the number of that variable among those of its type, null when the injector does not say
     */
    private static Boolean place(AnnotationNode at, Type variable, Object which, MethodNode code) {
        String kind = String.valueOf(value(at, "value"));
        int colon = kind.indexOf(':');
        if (colon >= 0) kind = kind.substring(0, colon);
        Object ordinal = value(at, "ordinal");
        int skip = ordinal instanceof Integer i && i > 0 ? i : 0;
        if (kind.equals("CONSTANT")) {
            Object constant = constant(list(value(at, "args")));
            if (constant == null) return null;
            for (AbstractInsnNode in : code.instructions) if (constant.equals(pushed(in)) && skip-- == 0) return true;
            return false;
        }
        if (kind.equals("STORE") || kind.equals("LOAD")) {
            // the kind of variable is all the code tells: a method without any double in a local variable has no place to change one
            if (variable == null) return null;
            int op = variable.getOpcode(kind.equals("STORE") ? Opcodes.ISTORE : Opcodes.ILOAD);
            if (code.localVariables != null && !code.localVariables.isEmpty()) {
                // the adapter ends in an error on a number the method does not have
                int least = which instanceof Integer i && i > 0 ? i : 0;
                boolean named = code.localVariables.stream().filter(v -> v.desc.equals(variable.getDescriptor())).count() > least;
                for (AbstractInsnNode in : code.instructions) if (in.getOpcode() == op && (named || !named((VarInsnNode) in, code))) return true;
                return false;
            }
            for (AbstractInsnNode in : code.instructions) if (in.getOpcode() == op) return true;
            return false;
        }
        if (!(value(at, "target") instanceof String target)) return null;
        target = DOTTED.matcher(target.replace(" ", "")).replaceFirst("L$1;$2");
        switch (kind) {
            case "INVOKE", "INVOKE_ASSIGN", "INVOKE_STRING", "FIELD" -> {
                boolean field = kind.equals("FIELD");
                Matcher m = MEMBER.matcher(target);
                if (!m.matches()) return null;
                String desc = m.group(3) == null ? null : field ? m.group(3).substring(1) : m.group(3);
                if (desc != null && field == m.group(3).startsWith("(")) return null;
                for (AbstractInsnNode in : code.instructions) {
                    boolean hit = field ? in instanceof FieldInsnNode f && matches(m, desc, f.owner, f.name, f.desc)
                            : in instanceof MethodInsnNode c && matches(m, desc, c.owner, c.name, c.desc);
                    if (hit && skip-- == 0) return true;
                }
                return false;
            }
            case "NEW" -> {
                Matcher made = CONSTRUCTION.matcher(target);
                if (made.matches()) {
                    for (AbstractInsnNode in : code.instructions) {
                        if (in instanceof MethodInsnNode c && c.name.equals("<init>") && c.owner.equals(made.group(2)) && c.desc.equals(made.group(1) + "V")
                                && skip-- == 0) return true;
                    }
                    return false;
                }
                Matcher m = CLASS.matcher(target);
                if (!m.matches()) return null;
                String type = m.group(1) != null ? m.group(1) : m.group(2);
                for (AbstractInsnNode in : code.instructions) {
                    if (in.getOpcode() == Opcodes.NEW && ((TypeInsnNode) in).desc.equals(type) && skip-- == 0) return true;
                }
                return false;
            }
            default -> {
                return null;
            }
        }
    }

    /** Whether the variable table has the variable this reads or writes; it lacks the ones the compiler made, like the iterator of a loop. */
    private static boolean named(VarInsnNode in, MethodNode code) {
        int at = code.instructions.indexOf(in) + (in.getOpcode() >= Opcodes.ISTORE ? 1 : 0);
        return code.localVariables.stream().anyMatch(v -> v.index == in.var && code.instructions.indexOf(v.start) <= at && at < code.instructions.indexOf(v.end));
    }

    /** The number or text of a CONSTANT point with that one argument; null for the others (zero as an int may also stand for a comparison). */
    private static Object constant(List<?> args) {
        if (args.size() != 1) return null;
        String[] arg = String.valueOf(args.get(0)).split("=", 2);
        if (arg.length != 2) return null;
        try {
            return switch (arg[0]) {
                case "floatValue" -> Float.valueOf(arg[1].trim());
                case "doubleValue" -> Double.valueOf(arg[1].trim());
                case "longValue" -> Long.valueOf(arg[1].trim().replaceAll("[lL]$", ""));
                case "intValue" -> Integer.parseInt(arg[1].trim()) == 0 ? null : Integer.valueOf(arg[1].trim());
                case "stringValue" -> arg[1];
                default -> null;
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Object pushed(AbstractInsnNode in) {
        int op = in.getOpcode();
        if (in instanceof LdcInsnNode l) return l.cst;
        if (in instanceof IntInsnNode i && op != Opcodes.NEWARRAY) return i.operand;
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return op - Opcodes.ICONST_0;
        if (op == Opcodes.LCONST_0 || op == Opcodes.LCONST_1) return (long) (op - Opcodes.LCONST_0);
        if (op >= Opcodes.FCONST_0 && op <= Opcodes.FCONST_2) return (float) (op - Opcodes.FCONST_0);
        if (op == Opcodes.DCONST_0 || op == Opcodes.DCONST_1) return (double) (op - Opcodes.DCONST_0);
        return null;
    }

    /**
     * The parameters of the target method a redirect takes along behind the call's own and never reads, off its end (Mixin lets a handler take as many as it wants).
     * Connector's adapter fits such a handler to another call by removing and adding parameters one by one and loses count when there are many.
     */
    private static boolean dropUnread(ClassNode node, MethodNode m, AnnotationNode injector) {
        if (!injector.desc.equals(REDIRECT) || m.instructions.size() == 0 || called(node, m)) return false;
        List<?> ats = list(value(injector, "at"));
        if (ats.size() != 1 || !"INVOKE".equals(value((AnnotationNode) ats.get(0), "value"))
                || !(value((AnnotationNode) ats.get(0), "target") instanceof String target) || target.indexOf('(') < 0) return false;
        Type[] args = Type.getArgumentTypes(m.desc);
        // the call's arguments and its instance; one more than needed when the call is static
        int keep = Type.getArgumentTypes(target.substring(target.indexOf('(')).replace(" ", "")).length + 1;
        for (List<AnnotationNode>[] as : java.util.Arrays.asList(m.visibleParameterAnnotations, m.invisibleParameterAnnotations)) {
            if (as == null) continue;
            if (as.length != args.length) return false;
            for (int i = 0; i < as.length; i++) if (as[i] != null && !as[i].isEmpty()) keep = Math.max(keep, i + 1);
        }
        int self = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        int[] slot = new int[args.length + 1];
        slot[0] = self;
        for (int i = 0; i < args.length; i++) slot[i + 1] = slot[i] + args[i].getSize();
        for (AbstractInsnNode in : m.instructions) {
            int var = in instanceof VarInsnNode v ? v.var : in instanceof IincInsnNode i ? i.var : -1;
            for (int i = keep; i < args.length; i++) if (var >= slot[i] && var < slot[i + 1]) keep = i + 1;
        }
        if (keep >= args.length) return false;
        int from = slot[keep], end = slot[args.length], gone = end - from, last = keep;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof VarInsnNode v && v.var >= end) v.var -= gone;
            else if (in instanceof IincInsnNode i && i.var >= end) i.var -= gone;
            else if (in instanceof FrameNode f && f.local != null && f.local.size() > self + keep) {
                f.local = new ArrayList<>(f.local);
                f.local.subList(self + keep, Math.min(self + args.length, f.local.size())).clear();
            }
        }
        if (m.localVariables != null) {
            m.localVariables.removeIf(v -> v.index >= from && v.index < end);
            for (LocalVariableNode v : m.localVariables) if (v.index >= end) v.index -= gone;
        }
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        if (m.parameters != null) m.parameters = m.parameters.size() == args.length ? new ArrayList<>(m.parameters.subList(0, last)) : null;
        if (m.visibleParameterAnnotations != null) m.visibleParameterAnnotations = java.util.Arrays.copyOf(m.visibleParameterAnnotations, last);
        if (m.invisibleParameterAnnotations != null) m.invisibleParameterAnnotations = java.util.Arrays.copyOf(m.invisibleParameterAnnotations, last);
        m.visibleAnnotableParameterCount = 0;
        m.invisibleAnnotableParameterCount = 0;
        m.maxLocals -= gone;
        m.signature = null;
        m.desc = Type.getMethodDescriptor(Type.getReturnType(m.desc), java.util.Arrays.copyOf(args, last));
        return true;
    }

    private static boolean called(ClassNode node, MethodNode handler) {
        for (MethodNode m : node.methods) for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(node.name) && c.name.equals(handler.name) && c.desc.equals(handler.desc)) return true;
            if (in instanceof InvokeDynamicInsnNode d) for (Object o : d.bsmArgs) {
                if (o instanceof Handle h && h.getOwner().equals(node.name) && h.getName().equals(handler.name) && h.getDesc().equals(handler.desc)) return true;
            }
        }
        return false;
    }

    /**
     * An entry in the handler's local variable table for its instance and every parameter, and one per parameter in its {@code MethodParameters}: Connector's
     * adapter counts parameters by the first and edits the second without asking whether it is there.
     */
    private static boolean nameParameters(ClassNode node, MethodNode m) {
        if (m.instructions.size() == 0) return false;
        Type[] args = Type.getArgumentTypes(m.desc);
        boolean listed = m.parameters != null && m.parameters.size() == args.length || m.parameters == null && args.length == 0;
        if (!listed) {
            m.parameters = new ArrayList<>();
            for (int i = 0; i < args.length; i++) m.parameters.add(new ParameterNode("lc$arg" + i, 0));
        }
        Set<Integer> known = new HashSet<>();
        if (m.localVariables != null) for (LocalVariableNode v : m.localVariables) known.add(v.index);
        List<LocalVariableNode> add = new ArrayList<>();
        LabelNode start = new LabelNode(), end = new LabelNode();
        int slot = 0;
        if ((m.access & Opcodes.ACC_STATIC) == 0 && !known.contains(slot++)) add.add(new LocalVariableNode("this", "L" + node.name + ";", null, start, end, 0));
        for (int i = 0; i < args.length; slot += args[i++].getSize()) {
            if (!known.contains(slot)) add.add(new LocalVariableNode("lc$arg" + i, args[i].getDescriptor(), null, start, end, slot));
        }
        if (add.isEmpty()) return !listed;
        m.instructions.insert(start);
        m.instructions.add(end);
        if (m.localVariables == null) m.localVariables = new ArrayList<>();
        m.localVariables.addAll(add);
        return true;
    }

    private static boolean matches(Matcher want, String desc, String owner, String name, String is) {
        return want.group(2).equals(name) && (want.group(1) == null || want.group(1).equals(owner)) && (desc == null || desc.equals(is));
    }

    /** Whether an {@code @At} in the annotation names a class of the jar as its injection point. */
    private static boolean ownPoint(Object value, Set<String> own) {
        if (value instanceof List<?> l) return l.stream().anyMatch(o -> ownPoint(o, own));
        if (!(value instanceof AnnotationNode a) || a.values == null) return false;
        // a selector may follow the class: "my.mod.BeforeFoo:FIRST"
        if (a.desc.equals(AT) && value(a, "value") instanceof String s && own.contains(s.split(":", 2)[0].replace('.', '/'))) return true;
        return ownPoint(a.values, own);
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static void set(AnnotationNode a, String key, Object v) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) {
            a.values.set(i + 1, v);
            return;
        }
        a.values.add(key);
        a.values.add(v);
    }

    private static List<?> list(Object v) {
        return v == null ? List.of() : v instanceof List<?> l ? l : List.of(v);
    }

    private static void dropRemap(List<?> values, int[] removed) {
        if (values == null) return;
        for (Object o : values) {
            if (o instanceof List<?> l) dropRemap(l, removed);
            if (!(o instanceof AnnotationNode a) || a.values == null) continue;
            if (FabricNames.mixinAnnotation(a.desc)) {
                for (int i = 0; i + 1 < a.values.size(); ) {
                    if (!"remap".equals(a.values.get(i))) {
                        i += 2;
                        continue;
                    }
                    a.values.subList(i, i + 2).clear();
                    removed[0]++;
                }
            }
            dropRemap(a.values, removed);
        }
    }
}
