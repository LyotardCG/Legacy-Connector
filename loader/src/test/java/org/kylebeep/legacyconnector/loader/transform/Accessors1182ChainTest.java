package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_ABSTRACT;
import static org.objectweb.asm.Opcodes.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.V17;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Accessor mixins of 1.18.2 mods whose target field 1.21.1 renamed, retyped or removed, through the call tables of a 1.18.2 jar's chain (stages B, C, D).
 * Before, each fell to the soft link (a default or no-op stand-in): BYG's surface rules got a null random factory and threw inside chunk generation, so
 * the world never finished loading (C2ME waits for the chunk forever); Repurposed Structures' pool additions, KubeJS's recipe condition context and
 * Bookshelf's creative tab setter did nothing. The rows that answer them existed only in stage A (1.16.5), which a 1.18.2 jar does not pass.
 */
class Accessors1182ChainTest {
    private static final Mc1201Tables T = Mc1201Tables.forSource("1.18.2");

    private static MethodNode accessor(ClassNode c, String method, String desc, String field) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, method, desc, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", field));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        c.methods.add(m);
        return m;
    }

    private static ClassNode iface(String name) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        c.name = name;
        c.superName = "java/lang/Object";
        return c;
    }

    @Test
    void theTemplatePoolSetterOfTheOldListTypeGoesToThePoolsOwnList() {
        ClassNode c = iface("test/StructurePoolAccessor");
        accessor(c, "mod$setTemplates", "(Ljava/util/List;)V", "templates");
        Mixin1201.Stats st = new Mixin1201.Stats();
        String pool = "net/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool";
        assertEquals(1, Mixin1201.standInRetypedAccessors(c, pool, new Mc1201Hierarchy(), T, st));
        var r = st.retypedAccessors.get("test/StructurePoolAccessor.mod$setTemplates(Ljava/util/List;)V");
        assertNotNull(r);
        assertTrue(r.toString().contains("setPoolTemplates"), r.toString());
    }

    @Test
    void theItemCategorySetterGoesToTheLayersTabMap() {
        ClassNode c = iface("test/AccessorItem");
        MethodNode m = accessor(c, "mod$setCreativeTab", "(Lorg/kylebeep/legacyconnector/v1_19_2/migrate/LegacyCreativeModeTab1192;)V", "category");
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedInstanceAccessor(m, "net/minecraft/world/item/Item", c.name, st, T));
        String helper = st.instanceStandIns.get(c.name + "." + m.name + m.desc);
        assertNotNull(helper);
        assertTrue(helper.contains("Tabs1192") && helper.contains("setItemCategory"), helper);
    }

    @Test
    void theRecipeManagerConditionContextGoesToTheReloadsContext() {
        ClassNode c = iface("test/RecipeManagerAccessor");
        MethodNode m = accessor(c, "getContext", "()Lnet/neoforged/neoforge/common/conditions/ICondition$IContext;", "context");
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedInstanceAccessor(m, "net/minecraft/world/item/crafting/RecipeManager", c.name, st, T));
        String helper = st.instanceStandIns.get(c.name + "." + m.name + m.desc);
        assertNotNull(helper);
        assertTrue(helper.contains("RecipeCompat") && helper.contains("recipeManagerContext"), helper);
    }

    /** Copycats+ copies a block's model data key by key; with an empty map its blocks drew nothing. */
    @Test
    void theModelDataMapAccessorReadsTheDatasOwnMap() {
        ClassNode c = iface("test/ModelDataMapAccessor");
        MethodNode m = accessor(c, "getBackingMap", "()Ljava/util/Map;", "backingMap");
        m.visibleAnnotations.get(0).values = null;
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedInstanceAccessor(m, "net/neoforged/neoforge/client/model/data/ModelData", c.name, st, T));
        String helper = st.instanceStandIns.get(c.name + "." + m.name + m.desc);
        assertNotNull(helper);
        assertTrue(helper.contains("ModelData1182") && helper.contains("backingMap"), helper);
    }

    @Test
    void theSurfaceSystemRandomFactoryIsNoiseRandom() {
        String key = T.members.keySet().stream()
                .filter(k -> k.startsWith("net/minecraft/world/level/levelgen/SurfaceSystem.randomFactory")).findFirst().orElse(null);
        assertNotNull(key, "a rename row for SurfaceSystem.randomFactory");
        assertEquals("noiseRandom", T.members.get(key));
    }

    /** ATM7 boot f48: structure_gel's jigsaw pieces place their templates with the piece's template manager, renamed with its type in 1.19. */
    @Test
    void theJigsawPieceTemplateManagerIsStructureTemplateManager() {
        String key = T.members.keySet().stream()
                .filter(k -> k.startsWith("net/minecraft/world/level/levelgen/structure/PoolElementStructurePiece.structureManager")).findFirst().orElse(null);
        assertNotNull(key, "a rename row for PoolElementStructurePiece.structureManager");
        assertEquals("structureTemplateManager", T.members.get(key));
    }

    @Test
    void theBlockPredicateResultOfARegistryIsTheResultItself() {
        var call = Mc1201Tables.forSource("1.18.2").calls.get(
                "net/minecraft/commands/arguments/blocks/BlockPredicateArgument$Result.create(Lnet/minecraft/core/Registry;)Ljava/util/function/Predicate;");
        assertNotNull(call);
        assertTrue(call.toString().contains("BlockPredicates1171"), call.toString());
    }
}
