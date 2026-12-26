package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod that asks FML or the server for the game's version is told the one it was built for. Several versions share one shim, whose {@code Loader} can only name
 * its own (1.7.10 or 1.12.2); a 1.6.4 mod then took the 1.7.10 line of its author's version file and told the player to install that build. Every mod asks for
 * itself only, so the answer is given where it asks: {@code Loader.getMCVersionString}, {@code Loader.getMinecraftModContainer}, {@code Loader.MC_VERSION},
 * {@code FMLInjectionData.data} and {@code MinecraftServer.getMinecraftVersion}. (A version that a mod reads from the list of all mods is still the shim's.)
 */
public final class AskedGameVersion {
    private static final String SHIM = "legacyconnector/";
    private static final String STRING = "()Ljava/lang/String;";

    private AskedGameVersion() {}

    /** Number of questions in {@code node} that are now answered with {@code version}. */
    public static int apply(ClassNode node, String version) {
        int n = 0;
        for (MethodNode method : node.methods) {
            int before = n;
            for (AbstractInsnNode insn = method.instructions.getFirst(), next; insn != null; insn = next) {
                next = insn.getNext();
                if (insn instanceof FieldInsnNode f) {
                    if (f.getOpcode() == Opcodes.GETSTATIC && f.name.equals("MC_VERSION") && fml(f.owner, "common/Loader") && f.desc.equals("Ljava/lang/String;")) {
                        method.instructions.set(f, new LdcInsnNode(version));
                        n++;
                    }
                    continue;
                }
                if (!(insn instanceof MethodInsnNode m) || !m.owner.startsWith(SHIM)) continue;
                boolean loader = fml(m.owner, "common/Loader");
                if (loader && m.name.equals("getMCVersionString") && m.desc.equals(STRING)) {
                    answer(method, m, "Minecraft " + version);
                } else if (m.name.equals("getMinecraftVersion") && m.desc.equals(STRING) && m.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && m.owner.endsWith("/net/minecraft/server/MinecraftServer")) {
                    answer(method, m, version);
                } else if (loader && m.name.equals("getMinecraftModContainer") && m.desc.startsWith("()L")) {
                    String container = Type.getReturnType(m.desc).getInternalName();
                    answer(method, m, version);
                    // the LDC stands where the call stood
                    AbstractInsnNode ldc = next == null ? method.instructions.getLast() : next.getPrevious();
                    method.instructions.insert(ldc, new MethodInsnNode(Opcodes.INVOKESTATIC, container, "mcc$of", "(Ljava/lang/String;)L" + container + ";", false));
                } else if (m.getOpcode() == Opcodes.INVOKESTATIC && fml(m.owner, "relauncher/FMLInjectionData") && m.name.equals("data") && m.desc.equals("()[Ljava/lang/Object;")) {
                    method.instructions.insertBefore(m, new LdcInsnNode(version));
                    m.name = "mcc$data";
                    m.desc = "(Ljava/lang/String;)[Ljava/lang/Object;";
                } else {
                    continue;
                }
                n++;
            }
            if (n > before) method.maxStack++;
        }
        return n;
    }

    /** The receiver goes (it was asked for, as the mod wrote it), the answer stands in its place. */
    private static void answer(MethodNode method, MethodInsnNode call, String answer) {
        method.instructions.insertBefore(call, new InsnNode(Opcodes.POP));
        method.instructions.set(call, new LdcInsnNode(answer));
    }

    private static boolean fml(String owner, String name) {
        return owner.startsWith(SHIM) && (owner.endsWith("/cpw/mods/fml/" + name) || owner.endsWith("/net/minecraftforge/fml/" + name));
    }
}
