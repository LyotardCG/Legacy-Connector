package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Shadows of members 1.21.1 retyped: the mixin's own reads and calls take the way the same access takes in any other class, so its hooks stay. */
class RetypedShadows1201Test {
    private static final String NM = "net/minecraft/";
    private static final String PLACER = NM + "recipebook/ServerPlaceRecipe";
    private static final String RECIPE = "L" + NM + "world/item/crafting/Recipe;", HOLDER = "L" + NM + "world/item/crafting/RecipeHolder;";
    private static final String MARKER = "Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyMapDecorationType;";

    private static String read(String target, String name, String desc, String source, boolean isStatic) {
        ClassNode n = new ClassNode();
        n.name = "mod/ShadowMixin";
        FieldNode f = new FieldNode(isStatic ? Opcodes.ACC_STATIC : 0, name, desc, null, null);
        n.fields.add(f);
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "()V", null, null);
        if (!isStatic) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(isStatic ? Opcodes.GETSTATIC : Opcodes.GETFIELD, n.name, name, desc));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(m);
        assertTrue(Mixin1201.rerouteShadowedField(n, f, target, Mc1201Tables.forSource(source)), name + " of " + source);
        for (var in : m.instructions) {
            assertTrue(!(in instanceof FieldInsnNode), "no read of the shadow is left");
            if (in instanceof MethodInsnNode mi) return mi.owner.substring(mi.owner.lastIndexOf('/') + 1) + "." + mi.name;
        }
        return null;
    }

    @Test
    void readsOfRetypedFieldsGoToTheirHelpers() {
        String registries = "L" + NM + "core/RegistryAccess$Frozen;";
        for (String source : List.of("1.18.2", "1.19.2")) assertEquals("ShadowFields1182.registryHolder", read(NM + "server/MinecraftServer", "registryHolder", registries, source, false));
        String loom = NM + "client/gui/screens/inventory/LoomScreen";
        assertEquals("LoomShadows1182.resultBannerPatterns", read(loom, "resultBannerPatterns", "Ljava/util/List;", "1.18.2", false));
        assertEquals("LegacyLoomScreen1201.resultBannerPatterns", read(loom, "resultBannerPatterns", "Ljava/util/List;", "1.19.2", false));
        assertEquals("LegacyShadowFields1201.mapDecoration", read(NM + "world/level/storage/loot/functions/ExplorationMapFunction", "mapDecoration", MARKER, "1.19.2", false));
        assertEquals("DragonFightNbt1201.gateways", read(NM + "world/level/dimension/end/EndDragonFight", "gateways", "Ljava/util/List;", "1.18.2", false));
        assertEquals("RemovedCalls1201.inOpenWater", read(NM + "advancements/critereon/FishingHookPredicate", "inOpenWater", "Z", "1.20.1", false));
        assertEquals("Jukebox1201.items", read(NM + "world/level/block/entity/JukeboxBlockEntity", "items", "Lnet/minecraft/core/NonNullList;", "1.20.1", false));
        assertEquals("Jukebox1201.isPlaying", read(NM + "world/level/block/entity/JukeboxBlockEntity", "isPlaying", "Z", "1.20.1", false));
        String font = "Lnet/minecraft/client/gui/Font;", graphics = NM + "client/gui/GuiGraphics";
        assertEquals("MixinTargetClientCompat.screenFont", read(graphics, "font", font, "1.18.2", false));
        assertEquals("MixinTargetClientCompat.tooltipFont", read(graphics, "tooltipFont", font, "1.18.2", false));
        for (String source : List.of("1.18.2", "1.20.1")) assertEquals("LegacyShadowFields1201.defaultDecoration",
                read(NM + "world/level/storage/loot/functions/ExplorationMapFunction", "DEFAULT_DECORATION", MARKER, source, true));
        assertEquals("Structures1182.getFeature", read(NM + "world/level/levelgen/structure/StructureStart", "feature",
                "Lorg/kylebeep/legacyconnector/v1_18_2/world/structure/ConfiguredStructureFeature1182;", "1.18.2", false));
        assertEquals("ModelBakeryCompat.blockStateResources", read(NM + "client/resources/model/ModelBakery", "blockStateResources", "Ljava/util/Map;", "1.20.1", false));
        // an mc-fields row: a static field whose value a helper without arguments answers
        assertEquals("ClientGaps1192.selectedTabIndex", read(NM + "client/gui/screens/inventory/CreativeModeInventoryScreen", "selectedTab", "I", "1.19.2", true));
    }

    /** The method is still there, but its table is keyed in another way: the mixin's call goes to the helper as a call in any other class does. */
    @Test
    void aCallOfARekeyedShadowMethodGoesToItsHelper() {
        ClassNode n = new ClassNode();
        n.name = "mod/StateMixin";
        MethodNode shadow = new MethodNode(Opcodes.ACC_ABSTRACT, "populateNeighbours", "(Ljava/util/Map;)V", null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "fill", "(Ljava/util/Map;)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, n.name, shadow.name, shadow.desc, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(m);
        assertEquals(1, Mixin1201.rerouteShadowedCalls(n, List.of(NM + "world/level/block/state/StateHolder"), new Mc1201Hierarchy(), Mc1201Tables.get()));
        MethodInsnNode call = (MethodInsnNode) m.instructions.get(2);
        assertTrue(call.getOpcode() == Opcodes.INVOKESTATIC && call.owner.endsWith("/MiscCompat"), call.owner);
        assertEquals("(L" + NM + "world/level/block/state/StateHolder;Ljava/util/Map;)V", call.desc);
    }

    /** A static field 1.21.1 renamed and retyped is read under its new name and handed over in the old type (Athena's and Fusion's bakery hooks). */
    @Test
    void aRenamedStaticFieldIsReadAndConverted() {
        String bakery = NM + "client/resources/model/ModelBakery", location = "Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyModelResourceLocation;";
        ClassNode n = new ClassNode();
        n.name = "mod/BakeryMixin";
        FieldNode f = new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "MISSING_MODEL_LOCATION", location, null, null);
        n.fields.add(f);
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "()V", null, null);
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, n.name, f.name, f.desc));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.POP));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        n.methods.add(m);
        assertTrue(Mixin1201.rerouteShadowedField(n, f, bakery, Mc1201Tables.forSource("1.20.1")));
        FieldInsnNode read = (FieldInsnNode) m.instructions.get(0);
        assertEquals(bakery + ".MISSING_MODEL_VARIANT:Lnet/minecraft/client/resources/model/ModelResourceLocation;", read.owner + "." + read.name + ":" + read.desc);
        MethodInsnNode convert = (MethodInsnNode) m.instructions.get(1);
        assertEquals("constant(Lnet/minecraft/client/resources/model/ModelResourceLocation;)" + location, convert.name + convert.desc);
    }

    /** AbstractSkeleton.meleeGoal is the game's own goal, not the stand-in mods extend: a hook that only hands it to the goal selector keeps working. */
    @Test
    void aShadowTypedAsAStandInReadsTheGamesFieldWhenItIsOnlyUsedAsThat() {
        String standIn = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyMeleeAttackGoal", goal = "L" + NM + "world/entity/ai/goal/MeleeAttackGoal;";
        String selector = NM + "world/entity/ai/goal/GoalSelector", skeleton = NM + "world/entity/monster/AbstractSkeleton";
        for (boolean asStandIn : new boolean[] {false, true}) {
            ClassNode n = new ClassNode();
            n.name = "mod/SkeletonMixin";
            FieldNode f = new FieldNode(Opcodes.ACC_PRIVATE, "meleeGoal", "L" + standIn + ";", null, null);
            n.fields.add(f);
            MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "(L" + selector + ";)V", null, null);
            m.maxLocals = 2;
            m.maxStack = 2;
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            FieldInsnNode read = new FieldInsnNode(Opcodes.GETFIELD, n.name, "meleeGoal", f.desc);
            m.instructions.add(read);
            m.instructions.add(asStandIn ? new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/Goals", "add", "(L" + selector + ";L" + standIn + ";)V", false)
                    : new MethodInsnNode(Opcodes.INVOKEVIRTUAL, selector, "removeGoal", "(L" + NM + "world/entity/ai/goal/Goal;)V", false));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            n.methods.add(m);
            assertEquals(!asStandIn, Mixin1201.shadowOfReplacedClass(n, f, skeleton, new Mc1201Hierarchy()));
            assertEquals(asStandIn ? "L" + standIn + ";" : goal, f.desc);
            assertEquals(f.desc, read.desc);
        }
    }

    private static MethodNode shadow(ClassNode n, String name, String desc) {
        MethodNode s = new MethodNode(Opcodes.ACC_PROTECTED | Opcodes.ACC_ABSTRACT, name, desc, null, null);
        s.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(s);
        return s;
    }

    @Test
    void callsOfShadowsWhoseParametersChangedAreRewrittenInPlace() {
        ClassNode n = new ClassNode();
        n.name = "mod/PlacerMixin";
        n.superName = "java/lang/Object";
        MethodNode clicked = shadow(n, "handleRecipeClicked", "(" + RECIPE + "Z)V"), clear = shadow(n, "clearGrid", "(Z)V");
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "(" + RECIPE + ")V", null, null);
        m.maxLocals = 2;
        m.maxStack = 3;
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, n.name, "handleRecipeClicked", "(" + RECIPE + "Z)V", false));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, n.name, "clearGrid", "(Z)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(m);
        Mixin1201.rerouteShadowedCalls(n, List.of(PLACER), new Mc1201Hierarchy(), Mc1201Tables.get());
        assertEquals("(" + HOLDER + "Z)V", clicked.desc);
        assertEquals("()V", clear.desc);
        List<String> calls = new ArrayList<>();
        for (var in : m.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.name + mi.desc);
        assertTrue(calls.contains("handleRecipeClicked(" + HOLDER + "Z)V"), calls.toString());
        assertTrue(calls.contains("clearGrid()V"), calls.toString());
        assertTrue(n.methods.containsAll(List.of(clicked, clear)), "the shadows stay, in their new form");
    }
}
