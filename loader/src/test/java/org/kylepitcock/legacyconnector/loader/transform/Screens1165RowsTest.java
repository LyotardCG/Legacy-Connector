package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.16.5 screens, the client's connection and the player's input (forge-client lane, screens part): the rows reach their helpers. */
class Screens1165RowsTest {
    private static final String CLIENT = "org/kylepitcock/legacyconnector/v1_16_5/client/";
    private static final String SCREENS = CLIENT + "Screens1165";

    static ClassNode modClass(String name, String superName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        return node;
    }

    static List<MethodInsnNode> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i).toList();
    }

    static void migrate(ClassNode node) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.16.5"));
    }

    /** A static method that loads its parameters and makes one call (a constructor: NEW/DUP first). */
    static MethodNode call(int opcode, String owner, String name, String desc, String receiver) {
        boolean init = name.equals("<init>");
        String params = (receiver == null ? "" : "L" + receiver + ";") + desc.substring(1, desc.indexOf(')'));
        Type ret = init ? Type.getObjectType(owner) : Type.getReturnType(desc);
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "run", "(" + params + ")" + ret.getDescriptor(), null, null);
        if (init) {
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, owner));
            m.instructions.add(new InsnNode(Opcodes.DUP));
        }
        int slot = 0;
        if (receiver != null) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, slot++));
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, false));
        m.instructions.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        m.maxStack = slot + 2;
        m.maxLocals = slot;
        return m;
    }

    static MethodInsnNode only(MethodNode m, String name) {
        return calls(m).stream().filter(c -> c.name.equals(name)).findFirst().orElseThrow(() -> new AssertionError("no call " + name + " in " + names(m)));
    }

    static List<String> names(MethodNode m) {
        return calls(m).stream().map(c -> c.owner + "." + c.name).toList();
    }

    @Test
    void screenConstructorsGetTheArgumentsLaterVersionsAdded() {
        ClassNode node = modClass("mod/Screens", "java/lang/Object");
        MethodNode progress = call(Opcodes.INVOKESPECIAL, "net/minecraft/client/gui/screens/ProgressScreen", "<init>", "()V", null);
        String packDesc = "(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/server/packs/repository/PackRepository;Ljava/util/function/Consumer;"
                + "Ljava/io/File;Lnet/minecraft/network/chat/Component;)V";
        MethodNode packs = call(Opcodes.INVOKESPECIAL, "net/minecraft/client/gui/screens/packs/PackSelectionScreen", "<init>", packDesc, null);
        MethodNode creative = call(Opcodes.INVOKESPECIAL, "net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen", "<init>",
                "(Lnet/minecraft/world/entity/player/Player;)V", null);
        MethodNode sign = call(Opcodes.INVOKESPECIAL, "net/minecraft/client/gui/screens/inventory/SignEditScreen", "<init>",
                "(Lnet/minecraft/world/level/block/entity/SignBlockEntity;)V", null);
        node.methods.addAll(List.of(progress, packs, creative, sign));
        migrate(node);
        assertEquals("(Z)V", only(progress, "<init>").desc);
        assertTrue(names(progress).contains(SCREENS + ".clearAfterStop"), names(progress).toString());
        assertEquals("(Lnet/minecraft/server/packs/repository/PackRepository;Ljava/util/function/Consumer;Ljava/nio/file/Path;"
                + "Lnet/minecraft/network/chat/Component;)V", only(packs, "<init>").desc);
        assertTrue(names(packs).containsAll(List.of(SCREENS + ".packOutput", SCREENS + ".packPath")), names(packs).toString());
        assertEquals("(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/flag/FeatureFlagSet;Z)V", only(creative, "<init>").desc);
        assertEquals("(Lnet/minecraft/world/level/block/entity/SignBlockEntity;ZZ)V", only(sign, "<init>").desc);
    }

    @Test
    void screensTheGameOpensItselfGoThroughHelpers() {
        ClassNode node = modClass("mod/Opener", "java/lang/Object");
        MethodNode connect = call(Opcodes.INVOKESPECIAL, "net/minecraft/client/gui/screens/ConnectScreen", "<init>",
                "(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/Minecraft;Ljava/lang/String;I)V", null);
        MethodNode create = call(Opcodes.INVOKESTATIC, "net/minecraft/client/gui/screens/worldselection/CreateWorldScreen", "create",
                "(Lnet/minecraft/client/gui/screens/Screen;)Lnet/minecraft/client/gui/screens/worldselection/CreateWorldScreen;", null);
        node.methods.addAll(List.of(connect, create));
        migrate(node);
        assertEquals(List.of(SCREENS + ".connectScreen"), names(connect));
        assertEquals(Opcodes.INVOKESTATIC, calls(connect).get(0).getOpcode());
        assertEquals(List.of(SCREENS + ".createWorldScreen"), names(create), "1.16's create, createFresh after the 1.18 rename");
    }

    @Test
    void screenCallsReachHelpers() {
        ClassNode node = modClass("mod/ModScreen", "net/minecraft/client/gui/screens/Screen");
        MethodNode send = call(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/gui/screens/Screen", "sendMessage", "(Ljava/lang/String;Z)V", "mod/ModScreen");
        node.methods.add(send);
        migrate(node);
        assertEquals(List.of(CLIENT + "ScreenCalls1165.sendMessage"), names(send));
    }

    @Test
    void removedScreenFieldsReachHelpers() {
        ClassNode node = modClass("mod/ModScreen", "net/minecraft/client/gui/screens/Screen");
        MethodNode pass = new MethodNode(Opcodes.ACC_PUBLIC, "pass", "()Z", null, null);
        pass.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        pass.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, "mod/ModScreen", "passEvents", "Z"));
        pass.instructions.add(new InsnNode(Opcodes.IRETURN));
        pass.maxStack = 1;
        pass.maxLocals = 1;
        String access = "net/minecraft/client/gui/screens/options/AccessibilityOptionsScreen";
        String options = "[L" + CLIENT + "Option1165;";
        MethodNode put = new MethodNode(Opcodes.ACC_STATIC, "put", "(" + options + ")V", null, null);
        put.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        put.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, access, "OPTIONS", options));
        put.instructions.add(new InsnNode(Opcodes.RETURN));
        put.maxStack = 1;
        put.maxLocals = 1;
        node.methods.addAll(List.of(pass, put));
        migrate(node);
        assertEquals(List.of(CLIENT + "ScreenFields1165.passEvents"), names(pass));
        assertEquals(List.of(CLIENT + "ScreenFields1165.setAccessibilityOptions"), names(put), "a mod writes the options back with its own added");
    }

    @Test
    void controlsScreenBecameTheKeyBindsScreen() {
        Mc1201Tables t = Mc1201Tables.forSource("1.16.5");
        String controls = "net/minecraft/client/gui/screens/options/controls/";
        assertEquals(controls + "KeyBindsScreen", t.classes.get("net/minecraft/client/gui/screens/controls/ControlsScreen"));
        assertEquals(controls + "KeyBindsList", t.classes.get("net/minecraft/client/gui/screens/controls/ControlList"));
        assertEquals(controls + "KeyBindsList$Entry", t.classes.get("net/minecraft/client/gui/screens/controls/ControlList$Entry"));
        ClassNode entry = modClass("mod/KeyEntry", controls + "KeyBindsList$Entry");
        migrate(entry);
        ClassNode screen = modClass("mod/Controls", controls + "KeyBindsScreen");
        MethodNode set = new MethodNode(Opcodes.ACC_PUBLIC, "set", "(L" + controls + "KeyBindsList;)V", null, null);
        set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        set.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, "mod/Controls", "controlList", "L" + controls + "KeyBindsList;"));
        set.instructions.add(new InsnNode(Opcodes.RETURN));
        set.maxStack = 2;
        set.maxLocals = 2;
        screen.methods.add(set);
        migrate(screen);
        assertEquals(List.of(CLIENT + "Controls1165.setControlList"), names(set), "the mod's own list becomes the screen's");
        assertTrue(entry.methods.stream().anyMatch(m -> m.name.equals("refreshEntry") && m.desc.equals("()V")),
                "the entry answers 1.21.1's abstract refreshEntry");
    }

    @Test
    void clientConnectionCallsReachHelpers() {
        ClassNode node = modClass("mod/Net", "java/lang/Object");
        MethodNode score = call(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/multiplayer/ClientLevel", "setScoreboard",
                "(Lnet/minecraft/world/scores/Scoreboard;)V", "net/minecraft/client/multiplayer/ClientLevel");
        MethodNode add = call(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/multiplayer/ServerList", "add",
                "(Lnet/minecraft/client/multiplayer/ServerData;)V", "net/minecraft/client/multiplayer/ServerList");
        node.methods.addAll(List.of(score, add));
        migrate(node);
        assertEquals(List.of(CLIENT + "ClientNet1165.setScoreboard"), names(score));
        assertEquals(List.of(CLIENT + "ClientNet1165.addServer"), names(add));
    }

    @Test
    void lanServerListKeepsTheDirtyFlag() {
        ClassNode node = modClass("mod/Lan", "java/lang/Object");
        String list = "net/minecraft/client/server/LanServerDetection$LanServerList";
        MethodNode dirty = call(Opcodes.INVOKEVIRTUAL, list, "isDirty", "()Z", list);
        MethodNode servers = call(Opcodes.INVOKEVIRTUAL, list, "getServers", "()Ljava/util/List;", list);
        MethodNode clean = call(Opcodes.INVOKEVIRTUAL, list, "markClean", "()V", list);
        node.methods.addAll(List.of(dirty, servers, clean));
        migrate(node);
        String lan = "org/kylepitcock/legacyconnector/v1_19_2/migrate/LanServers1192.";
        assertEquals(List.of(lan + "isDirty"), names(dirty));
        assertEquals(List.of(lan + "getServers"), names(servers));
        assertEquals(List.of(lan + "markClean"), names(clean));
    }

    @Test
    void playerInputTickGetsTheSneakSpeed() {
        ClassNode node = modClass("mod/Input", "net/minecraft/client/player/Input");
        MethodNode tick = new MethodNode(Opcodes.ACC_PUBLIC, "tick", "(Z)V", null, null);
        tick.instructions.add(new InsnNode(Opcodes.RETURN));
        MethodNode caller = call(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/player/Input", "tick", "(Z)V", "net/minecraft/client/player/Input");
        node.methods.addAll(List.of(tick, caller));
        migrate(node);
        assertEquals(List.of(CLIENT + "Player1165.inputTick"), names(caller));
        assertTrue(node.methods.stream().anyMatch(m -> m.name.equals("tick") && m.desc.equals("(ZF)V")), "the game's tick reaches the override");
    }

    @Test
    void statsListenerIsAStandIn() {
        assertEquals(CLIENT + "StatsUpdateListener1165",
                Mc1201Tables.forSource("1.16.5").classes.get("net/minecraft/client/gui/screens/achievement/StatsUpdateListener"));
    }
}
