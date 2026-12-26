package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod that asks for the game's version hears the one it was built for, at every place FML and the server gave it. */
class AskedGameVersionTest implements Opcodes {
    private static final String OLD = "legacyconnector/v1_7_10/cpw/mods/fml/", NEW = "legacyconnector/v1_12_2/net/minecraftforge/fml/", STRING = "Ljava/lang/String;";

    private static List<String> applied(int expected, String version, AbstractInsnNode... code) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "m", "()Ljava/lang/Object;", null, null);
        m.maxStack = 1;
        for (AbstractInsnNode i : code) m.instructions.add(i);
        m.instructions.add(new InsnNode(ARETURN));
        ClassNode c = new ClassNode();
        c.version = V1_6;
        c.name = "mod/Version";
        c.superName = "java/lang/Object";
        c.methods.add(m);
        assertEquals(expected, AskedGameVersion.apply(c, version));
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode call) out.add(call.owner.substring(call.owner.lastIndexOf('/') + 1) + "." + call.name + call.desc);
            else if (i instanceof LdcInsnNode l) out.add("'" + l.cst + "'");
            else if (i instanceof FieldInsnNode f) out.add(f.name);
            else if (i.getOpcode() == POP) out.add("pop");
        }
        return out;
    }

    private static AbstractInsnNode loader(String fml) {
        return new MethodInsnNode(INVOKESTATIC, fml + "common/Loader", "instance", "()L" + fml + "common/Loader;", false);
    }

    @Test
    void theVersionString() {
        assertEquals(List.of("Loader.instance()L" + OLD + "common/Loader;", "pop", "'Minecraft 1.6.4'"),
                applied(1, "1.6.4", loader(OLD), new MethodInsnNode(INVOKEVIRTUAL, OLD + "common/Loader", "getMCVersionString", "()" + STRING, false)));
        assertEquals(List.of("'1.7.2'"), applied(1, "1.7.2", new FieldInsnNode(GETSTATIC, OLD + "common/Loader", "MC_VERSION", STRING)));
    }

    @Test
    void theContainer() {
        String container = NEW + "common/MinecraftDummyContainer";
        assertEquals(List.of("Loader.instance()L" + NEW + "common/Loader;", "pop", "'1.11.2'", "MinecraftDummyContainer.mcc$of(" + STRING + ")L" + container + ";",
                        "MinecraftDummyContainer.getVersion()" + STRING),
                applied(1, "1.11.2", loader(NEW), new MethodInsnNode(INVOKEVIRTUAL, NEW + "common/Loader", "getMinecraftModContainer", "()L" + container + ";", false),
                        new MethodInsnNode(INVOKEVIRTUAL, container, "getVersion", "()" + STRING, false)));
    }

    @Test
    void theLaunchData() {
        assertEquals(List.of("'1.5.2'", "FMLInjectionData.mcc$data(" + STRING + ")[Ljava/lang/Object;"),
                applied(1, "1.5.2", new MethodInsnNode(INVOKESTATIC, OLD + "relauncher/FMLInjectionData", "data", "()[Ljava/lang/Object;", false)));
    }

    @Test
    void theServer() {
        String server = "legacyconnector/v1_12_2/net/minecraft/server/MinecraftServer";
        assertEquals(List.of("pop", "'1.8.9'"),
                applied(1, "1.8.9", new InsnNode(ACONST_NULL), new MethodInsnNode(INVOKEVIRTUAL, server, "getMinecraftVersion", "()" + STRING, false)));
    }

    @Test
    void aModsOwnMethodsStay() {
        assertEquals(List.of("Loader.getMCVersionString()" + STRING, "MC_VERSION"),
                applied(0, "1.6.4", new MethodInsnNode(INVOKESTATIC, "mod/cpw/mods/fml/common/Loader", "getMCVersionString", "()" + STRING, false),
                        new InsnNode(NOP), new FieldInsnNode(GETSTATIC, "mod/Version", "MC_VERSION", STRING)));
    }
}
