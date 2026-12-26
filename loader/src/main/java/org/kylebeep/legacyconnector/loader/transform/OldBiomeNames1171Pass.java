package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mods for 1.17.1 and older that choose biomes by the text of their name ({@code event.getName().getPath().contains("giant")},
 * {@code biome.getRegistryName().toString()} looked up in a config list) know the names from before 1.18, which renamed twelve vanilla biomes
 * ({@code giant_tree_taiga} is {@code old_growth_pine_taiga}). Reading the text right after the name was asked goes to {@code BiomeNames1165}, which
 * answers the old spelling for those biomes and the text itself for everything else. The id object keeps the current name, so it still equals the
 * game's biome keys, and an old name given to a registry is found as before. Names are the host's.
 */
final class OldBiomeNames1171Pass {
    static final String ID = "net/minecraft/resources/ResourceLocation";
    static final String EVENT = "org/kylebeep/legacyconnector/v1_18_2/world/BiomeLoading1182";
    static final String NAMES = "org/kylebeep/legacyconnector/v1_18_2/migrate/RegistryNames1182";
    static final String HELPER = "org/kylebeep/legacyconnector/v1_16_5/world/BiomeNames1165";

    private OldBiomeNames1171Pass() {}

    /** {@code nether}: the mod is older than 1.16, which renamed the Nether's biome. */
    static int apply(ClassNode node, boolean nether) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (!(in instanceof MethodInsnNode call) || !asksName(call)) continue;
                AbstractInsnNode next = in.getNext();
                while (next instanceof LineNumberNode || next instanceof LabelNode || next instanceof FrameNode) next = next.getNext();
                if (!(next instanceof MethodInsnNode text) || text.getOpcode() != Opcodes.INVOKEVIRTUAL || !text.desc.equals("()Ljava/lang/String;")
                        || !text.owner.equals(ID) && !text.owner.equals("java/lang/Object")) continue;
                if (!text.name.equals("getPath") && !text.name.equals("toString")) continue;
                text.setOpcode(Opcodes.INVOKESTATIC);
                text.owner = HELPER;
                text.name = (text.name.equals("getPath") ? "oldPath" : "oldString") + (nether ? "1152" : "");
                text.desc = "(L" + ID + ";)Ljava/lang/String;";
                n++;
            }
        }
        return n;
    }

    private static boolean asksName(MethodInsnNode call) {
        return call.owner.equals(EVENT) && call.name.equals("getName") || call.owner.equals(NAMES) && call.name.equals("getRegistryName")
                || call.name.equals("getRegistryName") && call.desc.equals("()L" + ID + ";");
    }
}
