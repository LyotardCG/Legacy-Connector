package org.kylebeep.legacyconnector.loader.transform;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Call-site redirects of a forward version (see {@code LegacyVersion#forward()}): a call whose method the 1.7.10 shim lacks or shapes
 * differently ({@code player.sendChatToPlayer(ChatMessageComponent)}, {@code GameRegistry.registerPlayerTracker}) becomes a static call to an
 * adapter. The stack shape stays the same, so stack map frames stay valid.
 *
 * <p>Table: {@code legacyconnector/forward/<id>/call-redirects.tsv}, one rule per line: {@code kind TAB owner TAB name TAB descriptor TAB
 * targetClass TAB targetMethod}. Kind {@code virtual} applies to virtual and interface calls on any shim type (not on the mods' own classes)
 * when the owner column is {@code *}, and on exactly one class when it is {@code =net/minecraft/...}; a {@code *} row needs its proof in
 * {@code tools/dev/forward-rule-owners.tsv}. The target is {@code static targetMethod(Object receiver, <the descriptor's arguments>)}. Kind {@code static}
 * applies to {@code INVOKESTATIC} on exactly that owner (a legacy name, relocated like the descriptor) and keeps the descriptor. In the
 * descriptor, owner and target class {@code {S}} stands for the prefix of the forwarded shim and {@code {O}} for the version's own shim
 * prefix; the descriptor is the one after relocation.</p>
 */
public final class ForwardRedirects {
    /** One rule: where the call goes, and whether the receiver is passed on (virtual) or there is none (static). */
    record Rule(String targetClass, String targetMethod, boolean isStatic) {}

    private static final Map<LegacyVersion, Map<String, Rule>> CACHE = new EnumMap<>(LegacyVersion.class);

    private ForwardRedirects() {}

    private static final String MINECART = "legacyconnector/v1_7_10/net/minecraft/entity/item/EntityMinecart";
    private static final String INVENTORY = "legacyconnector/v1_7_10/net/minecraft/inventory/IInventory";

    /**
     * Before 1.6, {@code EntityMinecart} implemented {@code IInventory} itself (the 27 slots of the chest cart), so a mod's chest cart hands
     * {@code this} to {@code displayGUIChest} without declaring the interface. The 1.7.10 cart has the methods but not the interface, which
     * would make every 1.7.10 cart an inventory; carts of the older versions get it on their own class.
     */
    static boolean minecartIsInventory(ClassNode node, LegacyVersion version) {
        if (!version.isNotchSource() && version != LegacyVersion.V1_4_7 && version != LegacyVersion.V1_5_2) return false;
        if (!MINECART.equals(node.superName) || node.interfaces.contains(INVENTORY)) return false;
        node.interfaces.add(INVENTORY);
        node.signature = null; // a generic signature would list the interfaces too
        return true;
    }

    /** {@link #apply(ClassNode, LegacyVersion, Hierarchy)} without the mods' classes: only calls that name a shim class. */
    public static int apply(ClassNode node, LegacyVersion version) {
        return apply(node, version, null);
    }

    /** Number of calls redirected in {@code node}; {@code h} finds the shim class behind a mod class a call names (null: such calls stay). */
    public static int apply(ClassNode node, LegacyVersion version, Hierarchy h) {
        if (version.forward() == null) return 0;
        Map<String, Rule> rules = rules(version);
        if (rules.isEmpty()) return 0;
        Set<String> members = members(version);
        int n = 0;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode m)) continue;
                int op = m.getOpcode();
                if (op == Opcodes.INVOKESTATIC) {
                    Rule rule = m.owner.startsWith("legacyconnector/") ? rules.get("static " + m.owner + "." + m.name + m.desc)
                            : h != null && members.contains(m.name + m.desc) ? inherited(m, "static ", rules, h, version) : null;
                    if (rule == null) continue;
                    m.owner = rule.targetClass();
                    m.name = rule.targetMethod();
                    m.itf = false;
                    n++;
                } else if (op == Opcodes.INVOKEVIRTUAL || op == Opcodes.INVOKEINTERFACE || op == Opcodes.INVOKESPECIAL && !m.name.startsWith("<")) {
                    // kind "special": only a super call (invokespecial), whose target is the shim's own default; other calls dispatch to the mod's override
                    String kind = op == Opcodes.INVOKESPECIAL ? "special " : "virtual ";
                    // the compiler names the mod's own class for a method it inherits (this.playSound(...) in an entity): the row of the shim class above it holds
                    Rule rule = m.owner.startsWith("legacyconnector/") ? ruleOf(kind, m.owner, m, rules)
                            : h != null && members.contains(m.name + m.desc) ? inherited(m, kind, rules, h, version) : null;
                    if (rule == null) continue;
                    m.setOpcode(Opcodes.INVOKESTATIC);
                    m.owner = rule.targetClass();
                    m.name = rule.targetMethod();
                    m.desc = "(Ljava/lang/Object;" + m.desc.substring(1);
                    m.itf = false;
                    n++;
                }
            }
        }
        return n;
    }

    private static Rule ruleOf(String kind, String shimOwner, MethodInsnNode m, Map<String, Rule> rules) {
        Rule rule = rules.get(kind + shimOwner + "." + m.name + m.desc);
        return rule != null || kind.equals("static ") ? rule : rules.get(kind + m.name + m.desc);
    }

    /**
     * The rule for a call that names a mod class: the one a call on the first shim class above it would get (then on the shim interfaces, which hold no
     * inherited statics). Null, the call stays, when a mod class or interface on the way declares the method (it is the mod's own), when a class on the way is
     * not known, and when the superclass is a generated one (calls that name a generated class are not redirected either).
     *
     * <p>A virtual call may also meet an override in a mod class further down, which a helper that asks the game would pass by. It stays then, and
     * {@link ShimLinker}'s helper asks the object's class for it; unless a bridge gives those overrides the shape the helper calls
     * ({@link BridgeMethods#carries}).</p>
     */
    private static Rule inherited(MethodInsnNode m, String kind, Map<String, Rule> rules, Hierarchy h, LegacyVersion version) {
        Set<String> seen = new HashSet<>();
        List<String> shim = new ArrayList<>();
        ArrayDeque<String> interfaces = new ArrayDeque<>();
        for (String c = m.owner; c != null && !c.equals("java/lang/Object") && seen.add(c); ) {
            if (c.startsWith("legacyconnector/")) {
                shim.add(c);
                break;
            }
            ClassInfo info = h.find(c);
            if (info == null || h.isSynth(c) || info.hasMethod(m.name, m.desc)) return null;
            interfaces.addAll(info.interfaces);
            c = info.superName;
        }
        while (!kind.equals("static ") && !interfaces.isEmpty()) {
            String c = interfaces.poll();
            if (!seen.add(c) || h.isSynth(c)) continue;
            if (c.startsWith("legacyconnector/")) {
                shim.add(c);
                continue;
            }
            ClassInfo info = h.find(c);
            if (info == null || info.hasMethod(m.name, m.desc)) return null;
            interfaces.addAll(info.interfaces);
        }
        for (String c : shim) {
            Rule rule = ruleOf(kind, c, m, rules);
            if (rule == null) continue;
            if (kind.equals("virtual ") && h.overriddenBelow(m.owner, m.name + m.desc) && !BridgeMethods.carries(m.owner, m.name, m.desc, h, version)) return null;
            return rule;
        }
        return null;
    }

    private static final Map<LegacyVersion, Set<String>> MEMBERS = new EnumMap<>(LegacyVersion.class);

    /** Name + descriptor of every rule: the hierarchy is walked for calls of these only. */
    private static Set<String> members(LegacyVersion version) {
        Map<String, Rule> rules = rules(version);
        synchronized (MEMBERS) {
            return MEMBERS.computeIfAbsent(version, v -> {
                Set<String> out = new HashSet<>();
                for (String key : rules.keySet()) { // "kind [owner.]name(desc)ret"
                    int args = key.indexOf('(');
                    out.add(key.substring(Math.max(key.indexOf(' '), key.lastIndexOf('.', args)) + 1));
                }
                return Set.copyOf(out);
            });
        }
    }

    static synchronized Map<String, Rule> rules(LegacyVersion version) {
        return CACHE.computeIfAbsent(version, v -> {
            Map<String, Rule> out = new HashMap<>();
            for (String id : v.forwardTableIds()) { // 1.5.2 starts from the 1.6.4 rules
                String resource = "legacyconnector/forward/" + id + "/call-redirects.tsv";
                try (InputStream in = ForwardRedirects.class.getClassLoader().getResourceAsStream(resource)) {
                    if (in == null) continue;
                    BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                        if (line.isBlank() || line.startsWith("#")) continue;
                        String[] f = line.strip().split("\t");
                        if (f.length < 6) throw new IllegalStateException("Corrupt redirect rule in " + resource + ": " + line);
                        boolean isStatic = f[0].equals("static");
                        if (!isStatic && !f[0].equals("virtual") && !f[0].equals("special")) throw new IllegalStateException("Unknown redirect kind in " + resource + ": " + line);
                        String desc = expand(f[3], v);
                        String key = isStatic
                                ? "static " + v.linkPrefix() + org.kylebeep.legacyconnector.loader.mapping.ForwardRenames.map(v, f[1]) + "." + f[2] + desc
                                // "=owner": only calls on that class; any other text there is a note, the rule holds for every class of the game with such a method
                                : f[0] + " " + (f[1].startsWith("=") ? v.linkPrefix() + org.kylebeep.legacyconnector.loader.mapping.ForwardRenames.map(v, f[1].substring(1)) + "." : "") + f[2] + desc;
                        out.put(key, new Rule(expand(f[4], v), f[5].strip(), isStatic));
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("Corrupt redirect table " + resource, e);
                }
            }
            return Map.copyOf(out);
        });
    }

    private static String expand(String s, LegacyVersion v) {
        return s.replace("{S}", v.linkPrefix()).replace("{O}", v.shimPrefix());
    }
}
