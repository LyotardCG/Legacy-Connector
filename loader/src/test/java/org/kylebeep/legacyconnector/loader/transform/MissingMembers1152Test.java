package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Members of 1.14 and 1.15 that mods use and no table named: each goes to its helper or to the shape 1.21.1 has. */
class MissingMembers1152Test implements Opcodes {
    private static final String LC = "org/kylebeep/legacyconnector/";

    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    /** The members the calls of a method name after the migration ({@code owner.name+descriptor}). */
    private static List<String> after(String version, ClassNode c, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(ACC_PUBLIC, "test", "()V", null, null);
        for (AbstractInsnNode in : body) m.instructions.add(in);
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 30;
        m.maxLocals = 1;
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h, Mc1201Tables.loadChain(ForwardStage.chainFrom(version)));
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode call) out.add(call.owner + "." + call.name + call.desc);
            if (in instanceof FieldInsnNode f) out.add(f.owner + "." + f.name);
        }
        return out;
    }

    private static List<String> call(String version, int opcode, String owner, String name, String desc) {
        return after(version, cls("test/Caller", "java/lang/Object"), new MethodInsnNode(opcode, owner, name, desc, opcode == INVOKEINTERFACE));
    }

    private static void goesTo(List<String> calls, String member) {
        assertTrue(calls.stream().anyMatch(c -> c.startsWith(member)), member + " in " + calls);
    }

    @Test
    void callsGoToTheirHelpers() {
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            goesTo(call(version, INVOKESTATIC, "com/mojang/blaze3d/shaders/Program", "compileShader",
                    "(Lcom/mojang/blaze3d/shaders/Program$Type;Ljava/lang/String;Ljava/io/InputStream;)Lcom/mojang/blaze3d/shaders/Program;"),
                    LC + "v1_16_5/client/Shaders1165.compileShader(");
            goesTo(call(version, INVOKEINTERFACE, "com/mojang/blaze3d/vertex/VertexConsumer", "getVertexBuilder", "()Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
                    LC + "v1_15_2/migrate/Client1152.vertexBuilder(");
            goesTo(call(version, INVOKEVIRTUAL, "net/minecraft/world/entity/player/Player", "drop", "(Z)Z"), LC + "v1_15_2/migrate/Wrappers1152.dropSelected(");
            goesTo(call(version, INVOKEVIRTUAL, "net/minecraft/client/renderer/block/BlockRenderDispatcher", "renderModel",
                    "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;"
                            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/neoforged/neoforge/client/model/data/ModelData;)V"),
                    LC + "v1_16_5/client/BlockRender1165.renderBlockDamage(");
        }
    }

    @Test
    void aVehiclePlacesItsRidersByTheCallersCallback() {
        // the class is renamed (mc-classes.tsv) before the calls are read
        String entity = "Lnet/minecraft/world/entity/Entity;", move = "Lnet/minecraft/world/entity/Entity$MoveFunction;";
        goesTo(call("1.15.2", INVOKEVIRTUAL, "net/minecraft/world/entity/player/Player", "positionRider", "(" + entity + move + ")V"),
                LC + "v1_15_2/migrate/Misc1152.positionRider(");
        goesTo(call("1.15.2", INVOKEVIRTUAL, "net/minecraft/world/entity/player/Player", "repositionDirectPassengers", "(" + move + ")V"),
                LC + "v1_15_2/migrate/Misc1152.repositionDirectPassengers(");
    }

    @Test
    void aBlockAsksItsStateForTheOffset() {
        String desc = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;";
        goesTo(after("1.15.2", cls("test/Plant", "net/minecraft/world/level/block/Block"), new MethodInsnNode(INVOKEVIRTUAL, "test/Plant", "getOffset", desc, false)),
                LC + "v1_15_2/migrate/Misc1152.blockOffset(");
        // a mod's own method of that shape stays its own
        ClassNode own = cls("test/Own", "net/minecraft/world/level/block/Block");
        MethodNode m = new MethodNode(ACC_PUBLIC, "getOffset", desc, null, null);
        m.visitInsn(ACONST_NULL);
        m.visitInsn(ARETURN);
        m.maxStack = 1;
        m.maxLocals = 4;
        own.methods.add(m);
        goesTo(after("1.15.2", own, new MethodInsnNode(INVOKEVIRTUAL, "test/Own", "getOffset", desc, false)), "test/Own.getOffset(");
    }

    @Test
    void aBlockEntityReadsItsOwnCapabilities() {
        String desc = "()Llegacyconnector/v1_20_1/net/minecraftforge/common/capabilities/CapabilityDispatcher;";
        goesTo(after("1.15.2", cls("test/Tile", "net/minecraft/world/level/block/entity/BlockEntity"), new MethodInsnNode(INVOKEVIRTUAL, "test/Tile", "getCapabilities", desc, false)),
                "legacyconnector/v1_20_1/Caps1201.blockEntityCapabilities(");
    }

    @Test
    void fieldsAreReadThroughHelpers() {
        goesTo(after("1.14.4", cls("test/Lang", "java/lang/Object"), new FieldInsnNode(GETFIELD, "net/minecraft/locale/Language", "storage", "Ljava/util/Map;")),
                LC + "v1_15_2/migrate/LegacyLocale1152.storageOf(");
        goesTo(after("1.15.2", cls("test/Bolt", "java/lang/Object"), new FieldInsnNode(GETFIELD, "net/minecraft/server/level/ServerLevel", "globalEntities", "Ljava/util/List;")),
                LC + "v1_15_2/migrate/Misc1152.globalEntities(");
        goesTo(after("1.15.2", cls("test/Types", "net/minecraft/client/renderer/RenderStateShard"), new FieldInsnNode(GETSTATIC, "test/Types", "OUTLINE_TEXTURING",
                "Lnet/minecraft/client/renderer/RenderStateShard$TexturingStateShard;")), LC + "v1_16_5/client/OutlineTexturing1165.outlineTexturing(");
    }

    @Test
    void aTreeDecoratorIsMadeWithItsType() {
        String base = "net/minecraft/world/level/levelgen/feature/treedecorators/TreeDecorator", type = "L" + base + "Type;";
        ClassNode c = cls("test/Nest", base);
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "(" + type + ")V", null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitVarInsn(ALOAD, 1);
        init.visitMethodInsn(INVOKESPECIAL, base, "<init>", "(" + type + ")V", false);
        init.visitInsn(RETURN);
        init.maxStack = 2;
        init.maxLocals = 2;
        c.methods.add(init);
        String box = "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;";
        MethodNode place = new MethodNode(ACC_PUBLIC, "place", "(Lnet/minecraft/world/level/LevelAccessor;Ljava/util/Random;Ljava/util/List;Ljava/util/List;Ljava/util/Set;" + box + ")V", null, null);
        place.visitInsn(RETURN);
        place.maxLocals = 7;
        c.methods.add(place);
        goesTo(after("1.15.2", c, new VarInsnNode(ALOAD, 0), new FieldInsnNode(GETFIELD, "test/Nest", "type", type)), LC + "v1_15_2/migrate/TreeDecorators1152.typeField(");
        List<String> made = new ArrayList<>();
        for (AbstractInsnNode in : init.instructions) if (in instanceof MethodInsnNode call) made.add(call.owner + "." + call.name + call.desc);
        assertEquals(List.of(base + ".<init>()V", LC + "v1_15_2/migrate/TreeDecorators1152.made(Ljava/lang/Object;Ljava/lang/Object;)V"), made);
        assertTrue(c.methods.stream().anyMatch(m -> m.name.equals("type") && m.desc.equals("()" + type)), "type() for 1.21.1");
        assertTrue(c.methods.stream().anyMatch(m -> m.name.equals("place") && m.desc.equals("(L" + base + "$Context;)V")), "place(Context) for 1.21.1");
        List<String> bridged = new ArrayList<>();
        for (MethodNode m : c.methods) {
            if (!m.name.equals("place") || !m.desc.equals("(L" + base + "$Context;)V")) continue;
            for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode call) bridged.add(call.owner + "." + call.name + call.desc);
        }
        goesTo(bridged, LC + "v1_15_2/migrate/TreeDecorators1152.level(L" + base + "$Context;)Lnet/minecraft/world/level/LevelAccessor;");
        assertTrue(bridged.stream().anyMatch(b -> b.startsWith("test/Nest.place(Lnet/minecraft/world/level/LevelAccessor;")), bridged.toString());
    }

    @Test
    void theChildrenOfAModsCompoundIngredientAreReadFromTheIngredient() {
        ClassNode c = cls("test/Factory", "java/lang/Object");
        MethodNode m = new MethodNode(ACC_STATIC, "f", "(Ltest/ModList;)V", null, null);
        m.visitVarInsn(ALOAD, 0);
        m.visitMethodInsn(INVOKEVIRTUAL, "test/ModList", "children", "()Ljava/util/List;", false);
        m.visitInsn(POP);
        m.visitVarInsn(ALOAD, 0);
        m.visitMethodInsn(INVOKEVIRTUAL, "test/ModList", "getChildren", "()Ljava/util/Collection;", false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.maxStack = 1;
        m.maxLocals = 1;
        c.methods.add(m);
        CallRewrites1201.apply(c, Set.of("test/ModList"));
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode call) {
                assertEquals("compoundChildren(Lnet/minecraft/world/item/crafting/Ingredient;)Ljava/util/List;", call.name + call.desc);
                assertFalse(call.itf);
            }
        }
    }

    private static final String PROPERTIES = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;", COMPONENT = "Lnet/minecraft/network/chat/Component;";

    private static MethodInsnNode virtual(String owner, String name, String desc) {
        return new MethodInsnNode(INVOKEVIRTUAL, owner, name, desc, false);
    }

    @Test
    void theRecipeBookFlagsOfTheFurnaces() {
        String book = "net/minecraft/client/ClientRecipeBook", helper = LC + "v1_15_2/migrate/RemovedClient1152.";
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            for (String kind : new String[] {"Furnace", "BlastingFurnace", "Smoker"}) {
                for (String flag : new String[] {"GuiOpen", "FilteringCraftable"}) {
                    goesTo(call(version, INVOKEVIRTUAL, book, "is" + kind + flag, "()Z"), helper + "is" + kind + flag + "(");
                    goesTo(call(version, INVOKEVIRTUAL, book, "set" + kind + flag, "(Z)V"), helper + "set" + kind + flag + "(");
                }
            }
        }
    }

    /** A mod's own sign: 1.14's cursor on the tile, the line as text, no wood type. */
    @Test
    void aModsOwnSign() {
        String sup = "net/minecraft/world/level/block/entity/SignBlockEntity", signs = LC + "v1_15_2/migrate/Signs1152.";
        goesTo(after("1.14.4", cls("test/SignTile", sup), virtual("test/SignTile", "setCursorInfo", "(IIIZ)V")), signs + "setCursorInfo(");
        for (String name : new String[] {"getSelectedLine", "getCursorPos", "getSelectionPos"}) {
            goesTo(after("1.14.4", cls("test/SignTile", sup), virtual("test/SignTile", name, "()I")), signs + name + "(");
        }
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            goesTo(after(version, cls("test/SignTile", sup), virtual("test/SignTile", "getRenderMessage", "(ILjava/util/function/Function;)Ljava/lang/String;")),
                    signs + "renderMessage(");
        }
        for (String block : new String[] {"StandingSignBlock", "WallSignBlock"}) {
            String owner = "net/minecraft/world/level/block/" + block;
            goesTo(after("1.14.4", cls("test/Sign", owner), new VarInsnNode(ALOAD, 0), new InsnNode(ACONST_NULL),
                    new MethodInsnNode(INVOKESPECIAL, owner, "<init>", "(" + PROPERTIES + ")V", false)),
                    owner + ".<init>(Lnet/minecraft/world/level/block/state/properties/WoodType;" + PROPERTIES + ")V");
        }
    }

    @Test
    void drawingWithoutAMatrixStack() {
        String list = "net/minecraft/client/gui/components/AbstractSelectionList", panel = "net/neoforged/neoforge/client/gui/widget/ScrollPanel";
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            goesTo(after(version, cls("test/Options", list), virtual("test/Options", "renderBackground", "()V")),
                    LC + "v1_15_2/migrate/Gui1152.renderBackground(L" + list + ";)V");
            goesTo(after(version, cls("test/Panel", panel), new VarInsnNode(ALOAD, 0), new InsnNode(ICONST_0), new InsnNode(ICONST_0), new InsnNode(ICONST_0),
                    new InsnNode(ICONST_0), new InsnNode(ICONST_0), new InsnNode(ICONST_0), virtual("test/Panel", "drawGradientRect", "(IIIIII)V")),
                    "test/Panel.drawGradientRect(Lnet/minecraft/client/gui/GuiGraphics;IIIIII)V");
        }
    }

    @Test
    void aModThatDrawsAFinishedBufferItself() {
        String buffer = LC + "v1_20_1/migrate/CompatBufferBuilder", usage = "com/mojang/blaze3d/vertex/VertexFormatElement$Usage";
        String desc = "(Lcom/mojang/blaze3d/vertex/VertexFormat;IILjava/nio/ByteBuffer;)V";
        goesTo(call("1.14.4", INVOKEVIRTUAL, buffer, "getDrawMode", "()I"), LC + "v1_14_4/migrate/Buffer1144.drawMode(");
        goesTo(call("1.14.4", INVOKEVIRTUAL, buffer, "getVertexCount", "()I"), LC + "v1_14_4/migrate/Buffer1144.vertexCount(");
        goesTo(call("1.14.4", INVOKEVIRTUAL, usage, "preDraw", desc), LC + "v1_14_4/client/VertexArrays1144.preDraw(L" + usage + ";");
        goesTo(call("1.14.4", INVOKEVIRTUAL, usage, "postDraw", desc), LC + "v1_14_4/client/VertexArrays1144.postDraw(L" + usage + ";");
    }

    /** A call on the mod's own renderer class by the descriptor of the class it extends. */
    @Test
    void aModsRendererDrawnByHand() {
        goesTo(after("1.14.4", cls("test/Stag", "net/minecraft/client/renderer/entity/MobRenderer"),
                virtual("test/Stag", "render", "(Lnet/minecraft/world/entity/Mob;DDDFF)V")), LC + "v1_14_4/migrate/Renderers1144.render(");
        goesTo(after("1.14.4", cls("test/Golem", "net/minecraft/client/renderer/entity/LivingEntityRenderer"),
                virtual("test/Golem", "render", "(Lnet/minecraft/world/entity/LivingEntity;DDDFF)V")), LC + "v1_14_4/migrate/Renderers1144.render(");
    }

    @Test
    void oreFillersByName() {
        String rule = "net/minecraft/world/level/levelgen/structure/templatesystem/RuleTest";
        goesTo(call("1.15.2", INVOKESTATIC, rule, "byName", "(Ljava/lang/String;)L" + rule + ";"), LC + "v1_15_2/migrate/PredicateRuleTest1152.byName(");
        goesTo(call("1.15.2", INVOKEVIRTUAL, rule, "getName", "()Ljava/lang/String;"), LC + "v1_15_2/migrate/PredicateRuleTest1152.getName(");
    }

    /** Forge 28: the level asks its dimension, the {@code ...Body} methods do not. */
    @Test
    void theSkyOfALevelWithAndWithoutItsDimension() {
        String level = "net/minecraft/world/level/Level", env = LC + "v1_14_4/migrate/Env1144.", vec = "Lnet/minecraft/world/phys/Vec3;";
        String[][] calls = {{"getStarBrightness", "(F)F", "starBrightness"}, {"getStarBrightnessBody", "(F)F", "starBrightnessBody"},
                {"getSkyDarken", "(F)F", "skyDarken"}, {"getSunBrightnessBody", "(F)F", "skyBrightness"},
                {"getSkyColor", "(Lnet/minecraft/core/BlockPos;F)" + vec, "skyColor"}, {"getSkyColorBody", "(Lnet/minecraft/core/BlockPos;F)" + vec, "skyColorBody"},
                {"getCloudColor", "(F)" + vec, "cloudColor"}, {"getCloudColorBody", "(F)" + vec, "cloudColorBody"}};
        for (String[] c : calls) goesTo(call("1.14.4", INVOKEVIRTUAL, level, c[0], c[1]), env + c[2] + "(");
    }

    @Test
    void aModsOwnHopper() {
        String hooks = "net/neoforged/neoforge/items/VanillaInventoryCodeHooks", helper = LC + "v1_15_2/migrate/HopperHooks1152.";
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            goesTo(call(version, INVOKESTATIC, hooks, "extractHook", "(Lnet/minecraft/world/level/block/entity/Hopper;)Ljava/lang/Boolean;"), helper + "extractHook(Lnet/minecraft/world/level/block/entity/Hopper;)");
            goesTo(call(version, INVOKESTATIC, hooks, "getItemHandler", "(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/core/Direction;)"
                    + "Llegacyconnector/v1_20_1/net/minecraftforge/common/util/LazyOptional;"), helper + "getItemHandler(Lnet/minecraft/world/level/Level;DDD");
        }
    }
}
