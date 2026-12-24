package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Calls of 1.19.2 mods to members 1.21.1 changed (found by the offline probe of the top 1.19.2 mods): each one, made the way the mod makes it, ends at
 * the helper or the 1.21.1 member of its row in the real C+D chain.
 */
class ProbeGaps1192CallsTest implements Opcodes {
    private static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.19.2"));
    private static final String M = "org/kylepitcock/legacyconnector/v1_19_2/migrate/";
    private static final String INFO = "L" + M + "LegacySpriteInfo1192;";

    /** A class {@code mod/Caller} (extending {@code superName}) whose one method loads its arguments and makes the call; the calls after migration. */
    private static List<MethodInsnNode> migrate(String superName, int opcode, String owner, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/Caller";
        n.superName = superName;
        boolean instance = opcode != INVOKESTATIC;
        String params = (instance ? "L" + owner + ";" : "") + desc.substring(1, desc.indexOf(')'));
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "call", "(" + params + ")V", null, null);
        int slot = 0;
        for (Type t : Type.getArgumentTypes("(" + params + ")V")) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, false));
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.VOID) m.instructions.add(new InsnNode(ret.getSize() == 2 ? POP2 : POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = slot + 2;
        m.maxLocals = slot;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, CHAIN);
        List<MethodInsnNode> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) calls.add(c);
        return calls;
    }

    private static MethodInsnNode last(List<MethodInsnNode> calls) {
        assertTrue(!calls.isEmpty(), "a call is left");
        return calls.get(calls.size() - 1);
    }

    @Test
    void ownAtlasStitchingRunsOnTheCurrentStitcher() {
        String stitcher = "net/minecraft/client/renderer/texture/Stitcher";
        MethodInsnNode reg = last(migrate("java/lang/Object", INVOKEVIRTUAL, stitcher, "registerSprite", "(" + INFO + ")V"));
        assertEquals(M + "Atlases1192", reg.owner);
        assertEquals("registerSprite", reg.name);
        MethodInsnNode gather = last(migrate("java/lang/Object", INVOKEVIRTUAL, stitcher, "gatherSprites", "(L" + M + "LegacyStitcherLoader1192;)V"));
        assertEquals(M + "Atlases1192", gather.owner);
        assertEquals("gatherSprites", gather.name);
        MethodInsnNode info = last(migrate("java/lang/Object", INVOKESTATIC, "net/minecraft/client/renderer/texture/MissingTextureAtlasSprite", "info", "()" + INFO));
        assertEquals("missingInfo", info.name);
        MethodInsnNode pre = last(migrate("java/lang/Object", INVOKESTATIC, "net/neoforged/neoforge/client/ClientHooks", "onTextureStitchedPre",
                "(Lnet/minecraft/client/renderer/texture/TextureAtlas;Ljava/util/Set;)V"));
        assertEquals(M + "Atlases1192", pre.owner);
        assertEquals("stitchPre", pre.name);
        MethodInsnNode reload = last(migrate("java/lang/Object", INVOKEVIRTUAL, "net/minecraft/client/renderer/texture/TextureAtlas", "reload",
                "(Lnet/minecraft/client/renderer/texture/SpriteLoader$Preparations;)V"));
        assertTrue(reload.owner.endsWith("/Atlases1165") && reload.name.equals("reload"), reload.owner + "." + reload.name);
    }

    @Test
    void staticNeighbourCheckThroughASubclassIsTheOldShape() {
        String desc = "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos$MutableBlockPos;Lnet/minecraft/world/level/pathfinder/PathType;)"
                + "Lnet/minecraft/world/level/pathfinder/PathType;";
        // a mod's own evaluator calls the inherited static unqualified: the owner is the mod's class
        MethodInsnNode c = last(migrate("net/minecraft/world/level/pathfinder/WalkNodeEvaluator", INVOKESTATIC, "mod/Caller", "checkNeighbourBlocks", desc));
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/PathfinderCompat1201", c.owner);
        assertEquals("checkNeighbourBlocks", c.name);
        assertEquals(desc, c.desc);
    }

    @Test
    void emptyMeshCheckAnswersForANullMesh() {
        MethodInsnNode c = last(migrate("java/lang/Object", INVOKEVIRTUAL, "com/mojang/blaze3d/vertex/MeshData", "isEmpty", "()Z"));
        assertTrue(c.owner.endsWith("/MixinTargetCompat"), c.owner);
        assertEquals("meshIsEmpty", c.name);
    }

    @Test
    void clientPackSourceAndGlyphRenderTypes() {
        MethodInsnNode src = last(migrate("java/lang/Object", INVOKEVIRTUAL, "net/minecraft/client/Minecraft", "getClientPackSource",
                "()Lnet/minecraft/client/resources/ClientPackSource;"));
        assertEquals(M + "ProbeClientGaps1192", src.owner);
        assertEquals("clientPackSource", src.name);
        String rt = "Lnet/minecraft/client/renderer/RenderType;";
        // a mod's own glyph class calls the old super constructor
        List<MethodInsnNode> calls = migrate("net/minecraft/client/gui/font/glyphs/BakedGlyph", INVOKESPECIAL, "net/minecraft/client/gui/font/glyphs/BakedGlyph",
                "<init>", "(" + rt + rt + rt + "FFFFFFFF)V");
        MethodInsnNode init = last(calls);
        assertEquals("<init>", init.name);
        assertEquals("(Lnet/minecraft/client/gui/font/GlyphRenderTypes;FFFFFFFF)V", init.desc);
        assertNotNull(calls.stream().filter(x -> x.name.equals("glyphRenderTypes")).findFirst().orElse(null), "the three types are combined");
    }

    @Test
    void listRowPaintTakesTheGraphics() {
        MethodInsnNode c = last(migrate("net/minecraft/client/gui/components/ObjectSelectionList", INVOKESPECIAL, "net/minecraft/client/gui/components/ObjectSelectionList",
                "renderItem", "(Lcom/mojang/blaze3d/vertex/PoseStack;IIFIIIII)V"));
        assertEquals("renderItem", c.name);
        assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;IIFIIIII)V", c.desc);
    }

    @Test
    void shaderBlendReadAndTheLastAppliedWrite() {
        String bm = "Lcom/mojang/blaze3d/shaders/BlendMode;";
        // the read goes through a library's shader class (an unknown subclass of ShaderInstance)
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/BlendCopier";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "copy", "(Lnet/minecraft/client/renderer/ShaderInstance;)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(GETFIELD, "net/minecraft/client/renderer/ShaderInstance", "blend", bm));
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(PUTSTATIC, "com/mojang/blaze3d/shaders/BlendMode", "lastApplied", bm));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, CHAIN);
        List<MethodInsnNode> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) {
            assertTrue(!(in instanceof org.objectweb.asm.tree.FieldInsnNode), "no field access is left");
            if (in instanceof MethodInsnNode c) calls.add(c);
        }
        assertEquals(2, calls.size());
        assertEquals("shaderBlend", calls.get(0).name);
        assertEquals("(Lnet/minecraft/client/renderer/ShaderInstance;)" + bm, calls.get(0).desc);
        assertEquals("setLastApplied", calls.get(1).name);
        assertTrue(calls.get(1).owner.endsWith("/Blend1201"), calls.get(1).owner);
    }

    @Test
    void goatHornSoundListReadsAsSoundEvents() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/SoundList";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "read", "()V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(GETSTATIC, "net/minecraft/sounds/SoundEvents", "GOAT_HORN_SOUND_VARIANTS",
                "Lcom/google/common/collect/ImmutableList;"));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, CHAIN);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : m.instructions) {
            assertTrue(!(in instanceof org.objectweb.asm.tree.FieldInsnNode), "no field read is left");
            if (in instanceof MethodInsnNode c) call = c;
        }
        assertNotNull(call);
        assertEquals(M + "ProbeGaps1192", call.owner);
        assertEquals("goatHornSounds", call.name);
    }

    @Test
    void chatSerializerSubclassBecomesAGsonAdapter() {
        String layer = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyComponentSerializer";
        String[][] cases = {{"net/minecraft/network/chat/Component$Serializer", layer}, {"net/minecraft/network/chat/Style$Serializer", layer + "$StyleAdapter"}};
        for (String[] c : cases) {
            ClassNode n = new ClassNode();
            n.version = V17;
            n.access = ACC_PUBLIC;
            n.name = "mod/TextAdapter";
            n.superName = c[0];
            MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
            init.instructions.add(new VarInsnNode(ALOAD, 0));
            init.instructions.add(new MethodInsnNode(INVOKESPECIAL, c[0], "<init>", "()V", false));
            init.instructions.add(new InsnNode(RETURN));
            n.methods.add(init);
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            h.add(n);
            Mc1201Migration.apply(n, h, CHAIN);
            assertEquals(c[1], n.superName);
            MethodInsnNode sup = null;
            for (AbstractInsnNode in : init.instructions) if (in instanceof MethodInsnNode mi) sup = mi;
            assertNotNull(sup);
            assertEquals(c[1], sup.owner);
            assertEquals("()V", sup.desc);
        }
    }
}
