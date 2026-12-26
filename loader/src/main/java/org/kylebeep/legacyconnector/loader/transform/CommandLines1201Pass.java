package org.kylebeep.legacyconnector.loader.transform;

import java.util.regex.Pattern;
import org.kylebeep.legacyconnector.loader.resource.FunctionConverter1201;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The command lines a mod's code runs ({@code getCommands().performPrefixedCommand(source, "give @p enchanted_book{...}")}) are in the dialect of its
 * version, as the lines of its functions are, and go through the same converter. Only constants in a method that runs a command, and only commands whose
 * arguments changed: a line put together at run time keeps the parts the converter does not know.
 */
final class CommandLines1201Pass {
    private static final Pattern LINE = Pattern.compile("\\s*/?(?:particle|give|clear|summon|setblock|fill|execute|item|loot|data)\\s.*", Pattern.DOTALL);

    private CommandLines1201Pass() {}

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (!runsCommands(m)) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (!(in instanceof LdcInsnNode ldc) || !(ldc.cst instanceof String line)) continue;
                String now = convert(line);
                if (now.equals(line)) continue;
                ldc.cst = now;
                n++;
            }
        }
        return n;
    }

    static String convert(String line) {
        if (!LINE.matcher(line).matches()) return line;
        try {
            return FunctionConverter1201.convertCommand(line);
        } catch (RuntimeException e) {
            return line; // the first part of a line, or one the old game refused too
        }
    }

    /** By the names of 1.14.4 to 1.18.2 and of 1.19 on. */
    private static boolean runsCommands(MethodNode m) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode call && (call.name.equals("performPrefixedCommand") || call.name.equals("performCommand"))
                    && call.desc.startsWith("(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)")) return true;
        }
        return false;
    }
}
