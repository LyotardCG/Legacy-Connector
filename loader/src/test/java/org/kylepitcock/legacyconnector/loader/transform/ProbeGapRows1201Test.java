package org.kylepitcock.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

/**
 * Rows for members the 1.20.1 link probe (top Modrinth Forge 1.20.1 mods) found missing on 1.21.1: each 1.20.1 reference is rewritten to the
 * 1.21.1 member or the layer helper that answers it.
 */
class ProbeGapRows1201Test {
    private static final String MIGRATE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";

    @Test
    void forgeFluidSpritesComeFromTheSpriteCache() {
        String desc = "(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)"
                + "[Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;";
        MethodNode m = call(INVOKESTATIC, "net/neoforged/neoforge/client/ClientHooks", "getFluidSprites", desc, 3, ARETURN);
        MethodInsnNode c = find(m, MIGRATE + "Members1201ClientCompat", "fluidSprites");
        assertNotNull(c);
        assertEquals(desc, c.desc);
    }

    @Test
    void netherLightingDropsTheMatrix() {
        MethodNode m = call(INVOKESTATIC, "com/mojang/blaze3d/platform/Lighting", "setupNetherLevel", "(Lorg/joml/Matrix4f;)V", 1, RETURN);
        MethodInsnNode c = find(m, "com/mojang/blaze3d/platform/Lighting", "setupNetherLevel");
        assertNotNull(c);
        assertEquals("()V", c.desc);
        assertTrue(hasPop(m), "the matrix argument is dropped from the stack");
    }

    @Test
    void reshapedServerMembersUseTheHelpers() {
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/world/level/block/entity/BeehiveBlockEntity", "storeBee", "(Lnet/minecraft/nbt/CompoundTag;IZ)V", 4, RETURN),
                "CallGaps1201", "storeBee");
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/server/MinecraftServer", "getAverageTickTime", "()F", 1, FRETURN), "CallGaps1201", "averageTickTime");
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/CrashReport", "getSaveFile", "()Ljava/io/File;", 1, ARETURN), "CallGaps1201", "crashSaveFile");
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/CrashReport", "saveToFile", "(Ljava/io/File;)Z", 2, IRETURN), "CallGaps1201", "crashSaveToFile");
    }

    @Test
    void removedInstanceFieldsAreReadThroughHelpers() {
        assertHelper(getField("net/minecraft/commands/arguments/selector/EntitySelector", "predicate", "Ljava/util/function/Predicate;"),
                "CallGaps1201", "selectorPredicate");
        assertHelper(getField("com/mojang/realmsclient/dto/RealmsServer", "ownerUUID", "Ljava/lang/String;"), "CallGapsClient1201", "realmsOwnerUuid");
    }

    /** A mod's GameRenderer.blitShader is 1.20.1's blit_screen program (position, uv, colour), not the 1.21.1 one that takes a position only. */
    @Test
    void aModsBlitShaderIsTheLegacyProgram() {
        assertHelper(getField("net/minecraft/client/renderer/GameRenderer", "blitShader", "Lnet/minecraft/client/renderer/ShaderInstance;"),
                "BlitScreenClient1201", "blitShader");
    }

    /** ClientBundleTooltip.Texture (dropped in 1.21.1) is the layer's enum of the bundle sheet's regions. */
    @Test
    void bundleTooltipRegionsAreTheLayersEnum() throws Exception {
        try (var in = ForwardStage.D_1201.open("mc-classes.tsv")) {
            String t = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(t.contains("net/minecraft/client/gui/screens/inventory/tooltip/ClientBundleTooltip$Texture\t" + MIGRATE + "BundleTooltipTexture1201"));
        }
    }

    /** DiggerItem.speed (1.21.1: the speed in the item's default Tool component) is read and written through DiggerSpeed1201. */
    @Test
    void diggerSpeedGoesThroughTheToolComponent() {
        String owner = "net/minecraft/world/item/DiggerItem";
        ClassNode c = cls();
        MethodNode m = method(c, "scale", "(L" + owner + ";)F");
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, owner, "speed", "F"));
        m.instructions.add(new InsnNode(FCONST_2));
        m.instructions.add(new InsnNode(FMUL));
        m.instructions.add(new FieldInsnNode(PUTFIELD, owner, "speed", "F"));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, owner, "speed", "F"));
        m.instructions.add(new InsnNode(FRETURN));
        Mc1201Migration.apply(c, hierarchy(c));
        verify(c);
        assertNotNull(find(m, MIGRATE + "DiggerSpeed1201", "speed"));
        assertNotNull(find(m, MIGRATE + "DiggerSpeed1201", "setSpeed"));
        for (AbstractInsnNode i : m.instructions) assertTrue(!(i instanceof FieldInsnNode f && f.name.equals("speed")), "no field access left");
    }

    /** Client members of the server list, the tab list and the options list reach their helpers (some shared with the older stages). */
    @Test
    void reshapedClientMembersUseTheHelpers() {
        String layer = "org/kylepitcock/legacyconnector/";
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/client/player/AbstractClientPlayer", "isSkinLoaded", "()Z", 1, IRETURN),
                "CallGapsClient1201", "playerSkinLoaded");
        assertNotNull(find(getField("net/minecraft/client/multiplayer/ClientPacketListener", "callbackScreen", "Lnet/minecraft/client/gui/screens/Screen;"),
                layer + "v1_19_2/migrate/GuiGaps1192", "callbackScreen"));
        assertNotNull(find(call(INVOKEVIRTUAL, "net/minecraft/client/multiplayer/ServerStatusPinger", "pingServer",
                "(Lnet/minecraft/client/multiplayer/ServerData;Ljava/lang/Runnable;)V", 3, RETURN), layer + "v1_16_5/client/ClientNet1165", "pingServer"));
        assertNotNull(find(call(INVOKEVIRTUAL, "net/minecraft/client/gui/components/OptionsList", "addBig", "(Lnet/minecraft/client/OptionInstance;)I", 2,
                IRETURN), layer + "v1_19_2/migrate/LinkGaps1192", "addBig"));
        assertNotNull(find(call(INVOKEVIRTUAL, "net/minecraft/client/multiplayer/ClientLevel", "addPlayer",
                "(ILnet/minecraft/client/player/AbstractClientPlayer;)V", 3, RETURN), layer + "v1_16_5/client/Renderers1165", "addPlayer"));
        String owner = "net/minecraft/client/multiplayer/ServerData";
        ClassNode c = cls();
        MethodNode m = method(c, "ping", "(L" + owner + ";)Z");
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new InsnNode(ICONST_1));
        m.instructions.add(new FieldInsnNode(PUTFIELD, owner, "pinged", "Z"));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, owner, "pinged", "Z"));
        m.instructions.add(new InsnNode(IRETURN));
        Mc1201Migration.apply(c, hierarchy(c));
        verify(c);
        assertNotNull(find(m, MIGRATE + "CallGapsClient1201", "serverPinged"));
        assertNotNull(find(m, MIGRATE + "CallGapsClient1201", "setServerPinged"));
    }

    /** 1.20.1's static Minecraft.crash(report) and Forge's CreativeModeTab background reach their 1.21.1 members. */
    @Test
    void crashAndTabBackgroundReachTheirMembers() {
        assertHelper(call(INVOKESTATIC, "net/minecraft/client/Minecraft", "crash", "(Lnet/minecraft/CrashReport;)V", 1, RETURN), "CallGapsClient1201", "crash");
        MethodNode m = call(INVOKEVIRTUAL, "net/minecraft/world/item/CreativeModeTab", "getBackgroundLocation", "()Lnet/minecraft/resources/ResourceLocation;", 1,
                ARETURN);
        assertNotNull(find(m, "net/minecraft/world/item/CreativeModeTab", "getBackgroundTexture"));
    }

    /** 1.20.1 block and fluid predicates (constants, constructors, fields, JSON) are built and read through PredicateGaps1201. */
    @Test
    void blockAndFluidPredicatesUseTheHelpers() {
        String c = "net/minecraft/advancements/critereon/";
        for (String[] k : new String[][]{{"BlockPredicate", "blockAny"}, {"FluidPredicate", "fluidAny"}, {"LightPredicate", "lightAny"}}) {
            ClassNode n = cls();
            MethodNode m = method(n, "any", "()L" + c + k[0] + ";");
            m.instructions.add(new FieldInsnNode(GETSTATIC, c + k[0], "ANY", "L" + c + k[0] + ";"));
            m.instructions.add(new InsnNode(ARETURN));
            Mc1201Migration.apply(n, hierarchy(n));
            verify(n);
            assertHelper(m, "PredicateGaps1201", k[1]);
        }
        ClassNode n = cls();
        MethodNode m = method(n, "make", "()L" + c + "BlockPredicate;");
        m.instructions.add(new TypeInsnNode(NEW, c + "BlockPredicate"));
        m.instructions.add(new InsnNode(DUP));
        for (int i = 0; i < 4; i++) m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, c + "BlockPredicate", "<init>",
                "(Lnet/minecraft/tags/TagKey;Ljava/util/Set;L" + c + "StatePropertiesPredicate;L" + c + "NbtPredicate;)V", false));
        m.instructions.add(new InsnNode(ARETURN));
        Mc1201Migration.apply(n, hierarchy(n));
        verify(n);
        assertNotNull(find(m, MIGRATE + "PredicateGaps1201", "newBlockPredicate"));
        for (AbstractInsnNode i : m.instructions) assertTrue(!(i instanceof TypeInsnNode t && t.getOpcode() == NEW), "no NEW left");
        assertHelper(getField(c + "BlockPredicate", "tag", "Lnet/minecraft/tags/TagKey;"), "PredicateGaps1201", "blockTag");
        assertHelper(getField(c + "BlockPredicate", "blocks", "Ljava/util/Set;"), "PredicateGaps1201", "blockSet");
        assertHelper(getField(c + "FluidPredicate", "fluid", "Lnet/minecraft/world/level/material/Fluid;"), "PredicateGaps1201", "fluidFluid");
        assertHelper(call(INVOKESTATIC, c + "BlockPredicate", "fromJson", "(Lcom/google/gson/JsonElement;)L" + c + "BlockPredicate;", 1, ARETURN),
                "PredicateGaps1201", "blockFromJson");
        assertHelper(call(INVOKEVIRTUAL, c + "MinMaxBounds", "serializeToJson", "()Lcom/google/gson/JsonElement;", 1, ARETURN), "PredicateGaps1201",
                "boundsToJson");
    }

    /** Constructors 1.21.1 gave another parameter get it from a helper: a subclass's super call too (a pack source of its own). */
    @Test
    void widenedConstructorsGetTheNewArgument() {
        String frs = "net/minecraft/server/packs/repository/FolderRepositorySource";
        ClassNode n = new ClassNode();
        n.version = V21;
        n.access = ACC_PUBLIC;
        n.name = "test/OwnSource";
        n.superName = frs;
        MethodNode m = new MethodNode(ACC_PUBLIC, "<init>", "(Ljava/nio/file/Path;)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, frs, "<init>",
                "(Ljava/nio/file/Path;Lnet/minecraft/server/packs/PackType;Lnet/minecraft/server/packs/repository/PackSource;)V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 2;
        m.maxStack = 4;
        n.methods.add(m);
        Mc1201Migration.apply(n, hierarchy(n));
        verify(n);
        assertNotNull(find(m, MIGRATE + "PredicateGaps1201", "packFolderValidator"));
        MethodInsnNode sup = find(m, frs, "<init>");
        assertEquals("(Ljava/nio/file/Path;Lnet/minecraft/server/packs/PackType;Lnet/minecraft/server/packs/repository/PackSource;"
                + "Lnet/minecraft/world/level/validation/DirectoryValidator;)V", sup.desc);
        MethodNode d = call(INVOKESTATIC, frs, "discoverPacks", "(Ljava/nio/file/Path;ZLjava/util/function/BiConsumer;)V", 3, RETURN);
        assertEquals("(Ljava/nio/file/Path;Lnet/minecraft/world/level/validation/DirectoryValidator;Ljava/util/function/BiConsumer;)V",
                find(d, frs, "discoverPacks").desc);
    }

    /** A FontSet subclass's super.reload(providers) gets filtered providers and the font options; fudgeSpawnLocation goes to the helper. */
    @Test
    void fontReloadAndSpawnFudgeReachTheirShapes() {
        String fs = "net/minecraft/client/gui/font/FontSet";
        MethodNode m = call(INVOKESPECIAL, fs, "reload", "(Ljava/util/List;)V", 2, RETURN);
        assertEquals("(Ljava/util/List;Ljava/util/Set;)V", find(m, fs, "reload").desc);
        assertNotNull(find(m, MIGRATE + "CallGapsClient1201", "unfilteredGlyphProviders"));
        assertNotNull(find(m, MIGRATE + "CallGapsClient1201", "currentFontOptions"));
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/server/level/ServerPlayer", "fudgeSpawnLocation", "(Lnet/minecraft/server/level/ServerLevel;)V", 2,
                RETURN), "CallGaps1201", "fudgeSpawnLocation");
    }

    /** 1.20.1's position_tex_lightmap_color program getter reaches the layer's copy. */
    @Test
    void lightmapProgramGetterUsesTheLayersCopy() {
        assertHelper(call(INVOKESTATIC, "net/minecraft/client/renderer/GameRenderer", "getPositionTexLightmapColorShader",
                "()Lnet/minecraft/client/renderer/ShaderInstance;", 0, ARETURN), "PositionTexLightmapColorClient1201", "get");
    }

    /** A plain new FoodProperties(...) of 1.20.1 is built by the record conversion; no NEW of the record is left. */
    @Test
    void newFoodPropertiesUsesTheRecordConversion() {
        String fp = "net/minecraft/world/food/FoodProperties";
        ClassNode n = cls();
        MethodNode m = method(n, "make", "()L" + fp + ";");
        m.instructions.add(new TypeInsnNode(NEW, fp));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new InsnNode(ICONST_4));
        m.instructions.add(new InsnNode(FCONST_1));
        m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new InsnNode(ICONST_1));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, "java/util/List", "of", "()Ljava/util/List;", true));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, fp, "<init>", "(IFZZZLjava/util/List;)V", false));
        m.instructions.add(new InsnNode(ARETURN));
        Mc1201Migration.apply(n, hierarchy(n));
        verify(n);
        assertNotNull(find(m, MIGRATE + "RecordFactories1201", "food"));
        for (AbstractInsnNode i : m.instructions) assertTrue(!(i instanceof TypeInsnNode t && t.getOpcode() == NEW), "no NEW left");
    }

    @Test
    void removedMobLeashMembersUseTheHelpers() {
        assertHelper(getField("net/minecraft/world/entity/Mob", "leashHolder", "Lnet/minecraft/world/entity/Entity;"), "CallGaps1201", "leashHolder");
        assertHelper(getField("net/minecraft/world/entity/Mob", "leashInfoTag", "Lnet/minecraft/nbt/CompoundTag;"), "CallGaps1201", "leashInfoTag");
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/world/entity/Mob", "restoreLeashFromSave", "()V", 1, RETURN), "CallGaps1201", "restoreLeashFromSave");
        assertHelper(call(INVOKEVIRTUAL, "net/minecraft/world/entity/Mob", "onLeashDistance", "(F)V", 2, RETURN), "CallGaps1201", "onLeashDistance");
    }

    /** A mod mob overriding 1.20.1's onLeashDistance(float): the layer calls it through LegacyLeashDistance. */
    @Test
    void aModLeashDistanceOverrideIsCalledThroughTheMarker() {
        ClassNode c = cls();
        c.name = "test/LeashAwareMob";
        c.superName = "net/minecraft/world/entity/PathfinderMob";
        MethodNode m = new MethodNode(ACC_PROTECTED, "onLeashDistance", "(F)V", null, null);
        c.methods.add(m);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 2;
        m.maxStack = 0;
        Mc1201Migration.apply(c, hierarchy(c));
        assertTrue(c.interfaces.contains(MIGRATE + "LegacyLeashDistance"), "the class implements the marker");
        assertTrue((m.access & ACC_PUBLIC) != 0, "the override is public for the interface call");
        verify(c);
    }

    /** A mod mob overriding 1.20.1's tickLeash(): 1.21.1 calls it through LegacyLeashTicker, and its super call runs 1.21.1's leash tick. */
    @Test
    void aModLeashTickOverrideIsCalledThroughTheMarker() {
        ClassNode c = cls();
        c.name = "test/LongLeashMob";
        c.superName = "net/minecraft/world/entity/animal/Animal";
        MethodNode m = new MethodNode(ACC_PROTECTED, "tickLeash", "()V", null, null);
        c.methods.add(m);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, "net/minecraft/world/entity/animal/Animal", "tickLeash", "()V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 1;
        m.maxStack = 1;
        Mc1201Migration.apply(c, hierarchy(c));
        assertTrue(c.interfaces.contains(MIGRATE + "LegacyLeashTicker"), "the class implements the marker");
        assertTrue((m.access & ACC_PUBLIC) != 0, "the override is public for the interface call");
        MethodInsnNode sup = find(m, MIGRATE + "CallGaps1201", "superTickLeash");
        assertNotNull(sup, "super.tickLeash() runs 1.21.1's leash tick");
        assertNull(find(m, "net/minecraft/world/entity/animal/Animal", "tickLeash"));
        verify(c);
    }

    @Test
    void styleFormattingCodecIsTheStyleCodec() {
        ClassNode c = cls();
        MethodNode m = method(c, "codec", "()Lcom/mojang/serialization/Codec;");
        m.instructions.add(new FieldInsnNode(GETSTATIC, "net/minecraft/network/chat/Style", "FORMATTING_CODEC", "Lcom/mojang/serialization/Codec;"));
        m.instructions.add(new InsnNode(ARETURN));
        Mc1201Migration.apply(c, hierarchy(c));
        assertHelper(m, "CallGaps1201", "styleFormattingCodec");
        verify(c);
    }

    @Test
    void imageWidgetConstructorsBuildTheTextureWidget() {
        String widget = "net/minecraft/client/gui/components/ImageWidget";
        for (String desc : new String[]{"(IILnet/minecraft/resources/ResourceLocation;)V", "(IIIILnet/minecraft/resources/ResourceLocation;)V"}) {
            ClassNode c = cls();
            MethodNode m = method(c, "make", "()L" + widget + ";");
            m.instructions.add(new TypeInsnNode(NEW, widget));
            m.instructions.add(new InsnNode(DUP));
            int ints = desc.startsWith("(IIII") ? 4 : 2;
            for (int i = 0; i < ints; i++) m.instructions.add(new InsnNode(ICONST_1));
            m.instructions.add(new InsnNode(ACONST_NULL));
            m.instructions.add(new MethodInsnNode(INVOKESPECIAL, widget, "<init>", desc, false));
            m.instructions.add(new InsnNode(ARETURN));
            Mc1201Migration.apply(c, hierarchy(c));
            assertHelper(m, "CallGapsClient1201", "imageWidget");
            for (AbstractInsnNode in : m.instructions) assertTrue(!(in instanceof TypeInsnNode t && t.getOpcode() == NEW), "no NEW of the abstract widget is left");
            verify(c);
        }
    }

    // --- helpers

    private static MethodNode call(int opcode, String owner, String name, String desc, int locals, int ret) {
        ClassNode c = cls();
        boolean instance = opcode != INVOKESTATIC;
        String mdesc = "(" + (instance ? "L" + owner + ";" : "") + desc.substring(1, desc.indexOf(')')) + ")" + desc.substring(desc.indexOf(')') + 1);
        MethodNode m = method(c, "run", mdesc);
        for (int i = 0; i < locals; i++) m.instructions.add(new VarInsnNode(loadOp(mdesc, i), i));
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, false));
        m.instructions.add(new InsnNode(ret));
        m.maxLocals = locals;
        Mc1201Migration.apply(c, hierarchy(c));
        verify(c);
        return m;
    }

    private static MethodNode getField(String owner, String name, String desc) {
        ClassNode c = cls();
        MethodNode m = method(c, "read", "(L" + owner + ";)" + desc);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, owner, name, desc));
        m.instructions.add(new InsnNode(ARETURN));
        Mc1201Migration.apply(c, hierarchy(c));
        verify(c);
        return m;
    }

    /** The load opcode for argument i of a descriptor whose arguments are references, ints or booleans only. */
    private static int loadOp(String desc, int index) {
        String args = desc.substring(1, desc.indexOf(')'));
        int i = 0, n = 0;
        while (i < args.length()) {
            char k = args.charAt(i);
            int end = i + 1;
            if (k == 'L') end = args.indexOf(';', i) + 1;
            else if (k == '[') { while (args.charAt(end) == '[') end++; if (args.charAt(end) == 'L') end = args.indexOf(';', end) + 1; else end++; }
            if (n == index) return k == 'L' || k == '[' ? ALOAD : ILOAD;
            n++;
            i = end;
        }
        throw new IllegalArgumentException(desc + " has no argument " + index);
    }

    private static void assertHelper(MethodNode m, String helperClass, String helper) {
        assertNotNull(find(m, MIGRATE + helperClass, helper), "expected a call of " + helperClass + "." + helper);
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof FieldInsnNode f) assertNull(f.owner.startsWith("net/") || f.owner.startsWith("com/mojang/") ? f.name : null, "field access left: " + f.name);
        }
    }

    private static boolean hasPop(MethodNode m) {
        for (AbstractInsnNode in : m.instructions) if (in.getOpcode() == POP) return true;
        return false;
    }

    private static MethodInsnNode find(MethodNode m, String owner, String name) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)) return c;
        }
        return null;
    }

    private static ClassNode cls() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ProbeGaps";
        n.superName = "java/lang/Object";
        return n;
    }

    private static MethodNode method(ClassNode n, String name, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, name, desc, null, null);
        n.methods.add(m);
        return m;
    }

    private static Mc1201Hierarchy hierarchy(ClassNode... nodes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : nodes) h.add(n);
        return h;
    }

    private static void verify(ClassNode c) {
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        new ClassReader(w.toByteArray()).accept(new ClassNode(), 0);
    }
}
