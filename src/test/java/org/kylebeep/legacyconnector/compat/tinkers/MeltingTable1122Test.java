package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What add-ons of Tinkers' Construct 1.12.2 are told an item melts into, when only its classes are there. The classes here have the original's shapes. */
class MeltingTable1122Test {
    public static class Match {
        public final Object of;
        public final int amount;

        Match(Object of, int amount) {
            this.of = of;
            this.amount = amount;
        }

        public static Match of(String ore, int amount) {
            return new Match(ore, amount);
        }

        public static Match of(Block block, int amount) {
            return new Match(new ItemStack(block), amount);
        }

        public static Match of(Item item, int amount) {
            return new Match(new ItemStack(item), amount);
        }

        public static Match of(ItemStack stack, int amount) {
            return new Match(stack, amount);
        }

        boolean matches(ItemStack stack) {
            if (of instanceof ItemStack s) return OreDictionary.itemMatches(s, stack, false);
            return OreDictionary.getOres((String) of, false).stream().anyMatch(o -> OreDictionary.itemMatches(o, stack, false));
        }
    }

    public static class Recipe {
        public final Match input;
        public final Fluid fluid;

        public Recipe(Match input, Fluid fluid) {
            this.input = input;
            this.fluid = fluid;
        }

        public Recipe(Match input, Fluid fluid, int temperature) {
            this(input, fluid);
        }

        public static Recipe forAmount(Match input, Fluid fluid, int heat) {
            return new Recipe(input, fluid);
        }
    }

    public static class Registry {
        static final List<Recipe> TABLE = new ArrayList<>();
        static final List<Integration> QUEUE = new ArrayList<>();

        public static void registerMelting(Recipe recipe) {
            TABLE.add(recipe);
        }

        public static void registerMelting(Item item, Fluid fluid, int amount) {
            TABLE.add(new Recipe(Match.of(item, amount), fluid));
        }

        public static void registerMelting(Block block, Fluid fluid, int amount) {
            TABLE.add(new Recipe(Match.of(block, amount), fluid));
        }

        public static void registerMelting(ItemStack stack, Fluid fluid, int amount) {
            TABLE.add(new Recipe(Match.of(stack, amount), fluid));
        }

        public static List<Integration> getMaterialIntegrations() {
            return List.copyOf(QUEUE);
        }

        static String getMelting(ItemStack stack) {
            for (Recipe r : TABLE) if (r.input.matches(stack)) return r.input.amount + " " + r.fluid.getName();
            return "nothing";
        }
    }

    public static class Smeltery {
        /** As the loader leaves the original's method: the call before, its melting half, the call after. */
        public static void registerOredictMeltingCasting(Fluid fluid, String suffix) {
            if (!OredictCasting1122.begin(fluid, suffix)) return;
            Set<Pair<String, Integer>> known = new LinkedHashSet<>(List.of(Pair.of("nugget" + suffix, 16), Pair.of("ingot" + suffix, 144), Pair.of("block" + suffix, 1296)));
            addKnownOreFluid(fluid, known);
            OredictCasting1122.record(fluid, suffix);
        }

        private static void addKnownOreFluid(Fluid fluid, Set<Pair<String, Integer>> known) {
            for (var k : known) Registry.registerMelting(new Recipe(Match.of(k.getLeft(), k.getRight()), fluid));
        }

        public static void registerRecipeOredictMelting() {}
    }

    public static class Material {
        public static int VALUE_Ore() {
            return 288;
        }
    }

    public static class Integration {
        public Material material;
        public Fluid fluid;
        String suffix;
        String[] needed;
        boolean integrated, preInit;
        /** Who the original's registry notes as the owner of the material. */
        Object owner;

        public Integration(Material material, Fluid fluid, String suffix, String... needed) {
            this.material = material;
            this.fluid = fluid;
            this.suffix = suffix;
            this.needed = needed;
        }

        /** The original's: the registered fluid of that name takes the place of the add-on's own object. */
        public void preInit() {
            if (preInit) return;
            preInit = true;
            owner = org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.active();
            if (fluid != null) fluid = FluidRegistry.getFluid(fluid.getName());
        }

        public void integrate() {
            if (integrated) return;
            for (String ore : needed) if (OreDictionary.getOres(ore, false).isEmpty()) return;
            integrated = true;
            Smeltery.registerOredictMeltingCasting(fluid, suffix);
        }
    }

    /** An installed Tinkers without copper: that holder stays empty. */
    public static class Fluids {
        public static Fluid iron = fluid("table_iron"), gold = fluid("table_gold"), obsidian = fluid("table_obsidian"), searedStone = fluid("table_stone"),
                zinc = fluid("table_zinc"), copper;
    }

    public static class Commons {}

    private static final MeltingTable1122.Api API = new MeltingTable1122.Api(Registry.class, Smeltery.class, Fluids.class, Commons.class, Integration.class, Recipe.class);

    private static Fluid fluid(String name) {
        Fluid f = new Fluid(name, new ResourceLocation("test:still"), new ResourceLocation("test:flow"));
        FluidRegistry.registerFluid(f);
        return f;
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void empty() {
        Registry.TABLE.clear();
        Registry.QUEUE.clear();
        OredictCasting1122.table(Registry.TABLE);
    }

    @AfterEach
    void forget() {
        OredictCasting1122.table(null);
    }

    @Test
    void theGamesMetalsAndStonesMelt() throws Exception {
        MeltingTable1122.fill(API);
        assertEquals("144 table_gold", Registry.getMelting(new ItemStack(Items.GOLD_INGOT)));
        assertEquals("16 table_iron", Registry.getMelting(new ItemStack(Items.IRON_NUGGET)));
        assertEquals("288 table_obsidian", Registry.getMelting(new ItemStack(Blocks.OBSIDIAN)));
        assertEquals("72 table_stone", Registry.getMelting(new ItemStack(Blocks.COBBLESTONE)));
        assertEquals("54 table_iron", Registry.getMelting(new ItemStack(Blocks.RAIL)));
        assertEquals("125 water", Registry.getMelting(new ItemStack(Items.SNOWBALL)));
        assertEquals("nothing", Registry.getMelting(new ItemStack(Items.STICK)));
    }

    @Test
    void aMetalWithoutAnIngotIsNotThere() throws Exception {
        MeltingTable1122.fill(API);
        assertTrue(Registry.TABLE.stream().noneMatch(r -> r.fluid == Fluids.zinc));
    }

    @Test
    void anAddOnsMetalMeltsAndIsStillCarriedOver() throws Exception {
        OreDictionary.registerOre("ingotTableAlloy", new ItemStack(Items.BRICK));
        Fluid alloy = fluid("table_alloy");
        Registry.QUEUE.add(new Integration(null, alloy, "TableAlloy", "ingotTableAlloy"));
        MeltingTable1122.fill(API);
        assertEquals("144 table_alloy", Registry.getMelting(new ItemStack(Items.BRICK)));
        assertSame(alloy, OredictCasting1122.recorded().get("TableAlloy"), "its casting is written for the installed Tinkers");
        assertNull(OredictCasting1122.recorded().get("Gold"), "the installed Tinkers' own metal is not");
    }

    @Test
    void aSecondFluidOfARegisteredNameIsTheRegisteredOne() throws Exception {
        OreDictionary.registerOre("ingotTableTwin", new ItemStack(Items.NETHERBRICK));
        Fluid registered = fluid("table_twin");
        var second = new Fluid("table_twin", new ResourceLocation("test:still"), new ResourceLocation("test:flow"));
        Registry.QUEUE.add(new Integration(null, second, "TableTwin", "ingotTableTwin"));
        MeltingTable1122.fill(API);
        assertEquals("144 table_twin", Registry.getMelting(new ItemStack(Items.NETHERBRICK)));
        assertSame(registered, Registry.TABLE.stream().filter(r -> r.input.of.equals("ingotTableTwin")).findFirst().orElseThrow().fluid);
        assertSame(registered, OredictCasting1122.recorded().get("TableTwin"));
    }

    /** Tools in saved worlds hold the id of their material: one its add-on only queued is named as before, whoever registers it. */
    @Test
    void aQueuedMaterialKeepsItsIdWhenTheTableIsFilled() throws Exception {
        var queued = new Integration(new Material(), null, "TableOwned");
        String before = FoundryTinkers1122.namespace(queued.owner);
        Registry.QUEUE.add(queued);
        MeltingTable1122.fill(API);
        assertEquals("tconstruct", ((legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer) queued.owner).getModId(), "registered as Tinkers");
        assertEquals("legacyconnector", before);
        assertEquals(before, FoundryTinkers1122.namespace(queued.owner));
        Object own = new org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122(
                new org.kylebeep.legacyconnector.core.LegacyModRecord("1.12.2", "plustic", "x.Y", null, null, metadata("plustic")));
        assertEquals("plustic", FoundryTinkers1122.namespace(own), "one its add-on registered itself is that add-on's");
    }

    private static com.google.gson.JsonObject metadata(String id) {
        var out = new com.google.gson.JsonObject();
        for (String key : new String[] {"modernId", "name"}) out.addProperty(key, id);
        out.addProperty("version", "");
        return out;
    }

    @Test
    void aMeltingHalfThatThrewDoesNotMarkWhatComesLater() {
        assertTrue(OredictCasting1122.begin(Fluids.gold, "TableBroken")); // and no record() after it
        Registry.registerMelting(Items.STICK, Fluids.gold, 7);
        Smeltery.registerOredictMeltingCasting(null, "TableNothing");
        assertFalse(OredictCasting1122.own(Registry.TABLE.get(0)), "an add-on's own entry is carried over");
    }

    @Test
    void onlyWhatAnAddOnRegisteredItselfIsCarriedOver() throws Exception {
        Registry.registerMelting(Items.STICK, Fluids.gold, 7);
        MeltingTable1122.fill(API);
        Registry.registerMelting(Items.BOWL, Fluids.gold, 8);
        assertEquals(List.of(7, 8), Registry.TABLE.stream().filter(r -> !OredictCasting1122.own(r)).map(r -> r.input.amount).toList());
    }

    @Test
    void aFluidThatIsNotRegisteredIsOnlyRecorded() {
        Smeltery.registerOredictMeltingCasting(new Fluid("table_unknown", new ResourceLocation("test:still"), new ResourceLocation("test:flow")), "TableUnknown");
        Smeltery.registerOredictMeltingCasting(null, "TableNone");
        assertTrue(Registry.TABLE.isEmpty());
        assertTrue(OredictCasting1122.recorded().containsKey("TableUnknown"));
        assertFalse(OredictCasting1122.recorded().containsKey("TableNone"));
    }

    @Test
    void theTableIsFilledBeforeTheFirstModAfterTinkers() {
        assertTrue(MeltingTable1122.isAfterTinkers("after:tconstruct;after:enderiointegrationtic;after:enderio"));
        assertTrue(MeltingTable1122.isAfterTinkers("required-after:mantle;required-after:tconstruct@[1.12.2-2.10,)"));
        assertFalse(MeltingTable1122.isAfterTinkers("before:tconstruct@[1.12.2-2.10.0.81,);after:enderio"));
        assertFalse(MeltingTable1122.isAfterTinkers("after:tconstructor"));
        assertFalse(MeltingTable1122.isAfterTinkers(""));
    }
}
