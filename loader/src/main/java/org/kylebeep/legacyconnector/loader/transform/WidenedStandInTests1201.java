package org.kylebeep.legacyconnector.loader.transform;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * {@code instanceof} of a game class the class map replaced by a stand-in that extends it. Mods extend and create the stand-in ({@code LegacyMeleeAttackGoal},
 * {@code LegacyImageButton}), but the game's own objects are plain {@code MeleeAttackGoal}s and {@code ImageButton}s, so after the rename
 * {@code goal instanceof MeleeAttackGoal} was false for all of them: a mod that takes the melee goal off vanilla mobs to put its own there left both. The test
 * asks for the game class, which the stand-ins are too. A class that also casts to the stand-in keeps the narrow test when the cast needs the stand-in's
 * own members; when all it does with the object is what the game class can do as well ({@link #OWN_MEMBERS}; Patchouli reads the position of the
 * recipe book button), the whole class moves to the game class.
 */
final class WidenedStandInTests1201 {
    private WidenedStandInTests1201() {}

    /**
     * What a stand-in has that the game class lacks, by the names in the mod's code: a class that uses none of these on it does not need the stand-in. Only
     * stand-ins that mods were seen to test and cast to are here, any other keeps the narrow test ({@code WidenedStandInTests1201Test} compares the list
     * with the class).
     */
    static final Map<String, Set<String>> OWN_MEMBERS = Map.of("org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyImageButton",
            Set.of("resourceLocation", "xTexStart", "yTexStart", "yDiffTex", "textureWidth", "textureHeight", "updateTooltip"));

    /** Runs after the class map; answers how many tests it changed. */
    static int apply(ClassNode node, Mc1201Tables tables) {
        Set<String> used = null;
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (!(in instanceof TypeInsnNode test) || test.getOpcode() != Opcodes.INSTANCEOF) continue;
                String host = tables.standInHosts().get(test.desc);
                if (host == null) continue;
                if (used == null) used = castOrNamed(node);
                if (used.contains(test.desc)) {
                    if (!onlyGameMembers(node, test.desc)) continue;
                    toGameClass(node, test.desc, host);
                    changed++;
                    continue;
                }
                test.desc = host;
                changed++;
            }
        }
        return changed;
    }

    /** Whether the class only tests and casts to {@code standIn} and uses members of it that the game class has as well. */
    private static boolean onlyGameMembers(ClassNode node, String standIn) {
        Set<String> own = OWN_MEMBERS.get(standIn);
        if (own == null || standIn.equals(node.superName)) return false;
        String type = "L" + standIn + ";";
        for (FieldNode f : node.fields) if (f.desc.contains(type)) return false;
        for (MethodNode m : node.methods) {
            if (m.desc.contains(type)) return false;
            if (m.instructions != null) {
                for (AbstractInsnNode in : m.instructions) {
                    switch (in) {
                        case TypeInsnNode t when t.desc.contains(standIn) && t.getOpcode() != Opcodes.CHECKCAST && t.getOpcode() != Opcodes.INSTANCEOF -> {
                            return false;
                        }
                        case FieldInsnNode f when f.desc.contains(type) || f.owner.equals(standIn) && (f.getOpcode() == Opcodes.GETSTATIC || own.contains(f.name)) -> {
                            return false;
                        }
                        case MethodInsnNode c when c.desc.contains(type) || c.owner.equals(standIn) && (c.getOpcode() != Opcodes.INVOKEVIRTUAL || own.contains(c.name)) -> {
                            return false;
                        }
                        case InvokeDynamicInsnNode d when d.desc.contains(type) || Arrays.toString(d.bsmArgs).contains(standIn) -> {
                            return false;
                        }
                        case LdcInsnNode ldc when ldc.cst instanceof Type t && t.getDescriptor().contains(type) -> {
                            return false;
                        }
                        case MultiANewArrayInsnNode a when a.desc.contains(type) -> {
                            return false;
                        }
                        default -> {
                        }
                    }
                }
            }
        }
        return true;
    }

    private static void toGameClass(ClassNode node, String standIn, String host) {
        String type = "L" + standIn + ";";
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof TypeInsnNode t && t.desc.equals(standIn)) t.desc = host;
                else if (in instanceof FieldInsnNode f && f.owner.equals(standIn)) f.owner = host;
                else if (in instanceof MethodInsnNode c && c.owner.equals(standIn)) c.owner = host;
                else if (in instanceof FrameNode frame) {
                    if (frame.local != null) frame.local.replaceAll(v -> standIn.equals(v) ? host : v);
                    if (frame.stack != null) frame.stack.replaceAll(v -> standIn.equals(v) ? host : v);
                }
            }
            if (m.localVariables != null) for (var v : m.localVariables) if (v.desc.equals(type)) v.desc = "L" + host + ";";
        }
    }

    private static Set<String> castOrNamed(ClassNode node) {
        Set<String> used = new HashSet<>();
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST) used.add(cast.desc);
                else if (in instanceof LdcInsnNode ldc && ldc.cst instanceof Type type && type.getSort() == Type.OBJECT) used.add(type.getInternalName());
            }
        }
        return used;
    }
}
