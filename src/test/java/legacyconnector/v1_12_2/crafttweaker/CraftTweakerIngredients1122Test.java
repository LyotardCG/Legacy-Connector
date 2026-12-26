package legacyconnector.v1_12_2.crafttweaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import legacyconnector.v1_12_2.crafttweaker.api.item.IIngredient;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.crafttweaker.api.item.IngredientAny;
import legacyconnector.v1_12_2.crafttweaker.api.item.IngredientOr;
import legacyconnector.v1_12_2.crafttweaker.api.item.ItemStackUnknown;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;
import legacyconnector.v1_12_2.crafttweaker.api.minecraft.CraftTweakerMC;
import legacyconnector.v1_12_2.crafttweaker.mc1120.item.MCItemStack;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.loader.LibraryBridges;

/** CraftTweaker 4's ingredients, item and liquid stacks as add-ons ask them. */
class CraftTweakerIngredients1122Test {
    private static Item gem;
    private static Item tool;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        gem = new Item();
        gem.setHasSubtypes(true);
        gem.setRegistryName("cttest", "gem");
        tool = new Item();
        tool.setMaxDamage(100);
        tool.setMaxStackSize(1);
        tool.setRegistryName("cttest", "tool");
    }

    private static MCItemStack stack(Item item, int count, int damage) {
        return new MCItemStack(new ItemStack(item, count, damage));
    }

    private static MCItemStack tagged(Item item, String key, int value) {
        ItemStack stack = new ItemStack(item, 1, 0);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger(key, value);
        stack.setTagCompound(tag);
        return new MCItemStack(stack);
    }

    @Test
    void aStackMatchesItsItemDamageAndAtLeastItsCount() {
        assertTrue(stack(gem, 2, 3).matches(stack(gem, 5, 3)));
        assertFalse(stack(gem, 2, 3).matches(stack(gem, 1, 3)), "fewer than asked for");
        assertTrue(stack(gem, 2, 3).anyAmount().matches(stack(gem, 1, 3)));
        assertFalse(stack(gem, 1, 3).matches(stack(gem, 1, 4)));
        assertTrue(stack(gem, 1, 3).anyDamage().matches(stack(gem, 1, 4)));
        assertFalse(stack(tool, 1, 3).matches(stack(tool, 1, 4)));
        assertFalse(stack(gem, 1, 3).matches((IItemStack) null));
        assertFalse(stack(gem, 1, 3).matches((ILiquidStack) null));
    }

    @Test
    void aTagMustBeHeldByTheOther() {
        MCItemStack plain = stack(gem, 1, 0), one = tagged(gem, "a", 1);
        assertTrue(plain.matches(one), "a stack without a tag does not ask about it");
        assertFalse(plain.matchesExact(one));
        assertFalse(one.matches(plain));
        assertTrue(one.matches(tagged(gem, "a", 1)));
        assertFalse(one.matches(tagged(gem, "a", 2)));
        MCItemStack more = tagged(gem, "a", 1);
        ((ItemStack) more.getInternal()).getTagCompound().setInteger("b", 2);
        assertTrue(one.matches(more));
        assertFalse(more.matches(one));
    }

    /** Equal by item, damage and count, yet apart in a hash map when the tags differ. */
    @Test
    void theHashHasTheTag() {
        MCItemStack one = tagged(gem, "a", 1), two = tagged(gem, "a", 2);
        assertEquals(one, two);
        assertTrue(one.hashCode() != two.hashCode());
        assertEquals(one.hashCode(), tagged(gem, "a", 1).hashCode());
        assertTrue(stack(gem, 1, 0).hashCode() != stack(gem, 1, 0).anyAmount().hashCode());
    }

    @Test
    void aStackSplitAwayHasNoCopies() {
        IItemStack two = stack(gem, 2, 1);
        two.splitStack(2);
        assertThrows(IllegalArgumentException.class, () -> two.withAmount(4));
        assertTrue(ItemStack.EMPTY.isEmpty());
        assertEquals(0, ItemStack.EMPTY.getCount());
    }

    @Test
    void aStackIsWrittenAsInAScript() {
        IItemStack value = stack(gem, 3, 2);
        String name = String.valueOf(Item.REGISTRY.getNameForObject(gem));
        assertEquals("<" + name + ":2> * 3", value.toCommandString());
        assertEquals("<" + name + ":2>", value.anyAmount().toCommandString());
        assertEquals("<" + name + ":*> * 3", value.anyDamage().toCommandString());
        assertEquals("<" + name + ">.withTag({a: 7})", tagged(gem, "a", 7).toCommandString());
        ItemStack listed = new ItemStack(gem, 1, 0);
        NBTTagCompound numbers = new NBTTagCompound();
        numbers.setIntArray("n", new int[] {1, 2});
        listed.setTagCompound(numbers);
        assertEquals("<" + name + ">.withTag({n: [1, 2] as int[]})", new MCItemStack(listed).toCommandString());
        assertEquals("<" + name + ">.withTag({display: {Name: \"a \\\"b\\\"\"}})", stack(gem, 1, 0).withDisplayName("a \"b\"").toCommandString());
    }

    @Test
    void namesAndLoreGoIntoTheTag() {
        IItemStack plain = stack(gem, 1, 0);
        IItemStack named = plain.withDisplayName("Ruby");
        assertEquals("Ruby", named.getDisplayName());
        assertTrue(named.hasDisplayName());
        assertFalse(plain.hasDisplayName());
        IItemStack lore = named.withLore(new String[] {"one"}).withLore(new String[] {"two", "three"});
        NBTTagList lines = ((ItemStack) lore.getInternal()).getTagCompound().getCompoundTag("display").getTagList("Lore", 8);
        assertEquals(List.of("one", "two", "three"), List.of(lines.getStringTagAt(0), lines.getStringTagAt(1), lines.getStringTagAt(2)));
        assertTrue(plain.withEmptyTag().hasTag() || ((ItemStack) plain.withEmptyTag().getInternal()).getTagCompound() == null);
        lore.setRepairCost(3);
        assertEquals(3, lore.getRepairCost());
        assertEquals(0, plain.getRepairCost());
        lore.clearCustomName();
        assertFalse(lore.hasDisplayName());
    }

    @Test
    void theItemAnswersForItself() {
        assertEquals(100, stack(tool, 1, 0).getMaxDamage());
        assertTrue(stack(tool, 1, 0).isDamageable());
        assertTrue(stack(tool, 1, 5).isItemDamaged());
        assertFalse(stack(tool, 1, 0).isStackable());
        assertTrue(stack(gem, 1, 0).isStackable());
        assertTrue(stack(gem, 1, 0).getHasSubtypes());
        assertFalse(stack(gem, 1, 0).isItemBlock());
        assertFalse(stack(gem, 1, 0).hasContainerItem());
        assertThrows(IllegalArgumentException.class, () -> stack(gem, 1, 0).getContainerItem());
        assertTrue(stack(gem, 1, 0).getEnchantments().isEmpty());
        assertTrue(stack(gem, 1, 0).getToolClasses().isEmpty());
        IItemStack five = stack(gem, 5, 1);
        assertEquals(2, five.splitStack(2).getAmount());
        assertEquals(3, five.getAmount());
        assertThrows(IllegalArgumentException.class, () -> new MCItemStack(ItemStack.EMPTY));
        assertTrue(MCItemStack.EMPTY.isEmpty());
        assertEquals(0.25f, five.percent(25).getChance());
    }

    @Test
    void changesGoToTheItem() {
        Item own = new Item();
        own.setRegistryName("cttest", "own");
        IItemStack value = stack(own, 1, 0);
        value.setMaxStackSize(7);
        value.setMaxDamage(33);
        assertEquals(7, value.getMaxStackSize());
        assertEquals(33, value.getMaxDamage());
        value.setBlockHardness(4); // no block: only a line in the log
        own.setUnlocalizedName("cttest.own");
        value.setDisplayName("Own thing");
        assertEquals("Own thing", value.getDisplayName());
    }

    @Test
    void oreEntriesOfAStack() {
        OreDictionary.registerOre("gemCttest", new ItemStack(gem, 1, 5));
        OreDictionary.registerOre("anyCttest", new ItemStack(gem, 1, OreDictionary.WILDCARD_VALUE));
        Set<String> names = stack(gem, 1, 5).getOres().stream().map(o -> o.getName()).collect(Collectors.toSet());
        assertEquals(Set.of("gemCttest", "anyCttest"), names);
        var entry = CraftTweakerMC.getOreDict("gemCttest");
        assertEquals("<ore:gemCttest>", entry.toCommandString());
        assertTrue(entry.matches(stack(gem, 1, 5)));
        assertFalse(entry.matches(stack(gem, 1, 6)));
        assertTrue(CraftTweakerMC.getOreDict("anyCttest").contains((IIngredient) entry));
        assertFalse(entry.contains((IIngredient) CraftTweakerMC.getOreDict("anyCttest")));
        assertEquals(entry, CraftTweakerMC.getOreDict("gemCttest"));
        IIngredient amounted = entry.amount(3);
        assertEquals("<ore:gemCttest> * 3", amounted.toCommandString());
        assertFalse(amounted.matches(stack(gem, 2, 5)));
        assertTrue(amounted.matches(stack(gem, 3, 5)));
        assertEquals("m", entry.marked("m").getMark());
    }

    @Test
    void alternatives() {
        IItemStack a = stack(gem, 1, 1), b = stack(gem, 1, 2);
        IIngredient or = a.or(b).or(null);
        assertTrue(or.matches(b));
        assertFalse(or.matches(stack(gem, 1, 3)));
        assertTrue(or.matches((IItemStack) null), "an empty alternative is the empty slot");
        assertEquals(a.toCommandString() + " | " + b.toCommandString() + " | null", or.toCommandString());
        assertEquals(List.of(a, b), or.getItems(), "an empty alternative lists nothing");
        assertSame(ItemStackUnknown.INSTANCE, or.applyNewTransform(a));
        assertThrows(IllegalStateException.class, ItemStackUnknown.INSTANCE::getName);
        IIngredient kept = new IngredientOr(a.transformNew(item -> b), b);
        assertTrue(kept.hasNewTransformers());
        assertSame(b, kept.applyNewTransform(a));
        IIngredient only = a.only(item -> item.getAmount() == 4);
        assertFalse(only.matches(a));
        assertTrue(only.matches(a.withAmount(4)));
        assertTrue(IngredientAny.INSTANCE.matches(a));
        assertEquals("<*>", IngredientAny.INSTANCE.toCommandString());
    }

    /** As a recipe ingredient the script's object is asked: conditions, any item, a tag. */
    @Test
    void aRecipeAsksTheScript() {
        ItemStack five = new ItemStack(gem, 1, 5), six = new ItemStack(gem, 1, 6);
        var picky = CraftTweakerMC.getIngredient(CraftTweakerMC.getIItemStack(new ItemStack(gem, 1, OreDictionary.WILDCARD_VALUE))
                .only(item -> item != null && item.getDamage() == 5));
        assertTrue(picky.apply(five));
        assertFalse(picky.apply(six));
        assertFalse(picky.isSimple());
        assertTrue(CraftTweakerMC.getIngredient(IngredientAny.INSTANCE).apply(six));
        assertEquals(0, CraftTweakerMC.getIngredient(IngredientAny.INSTANCE).getMatchingStacks().length);
        var two = CraftTweakerMC.getIngredient(stack(gem, 1, 5).or(stack(gem, 1, 6)));
        assertTrue(two.apply(five) && two.apply(six));
        assertEquals(2, two.getMatchingStacks().length);
        var withTag = CraftTweakerMC.getIngredient(tagged(gem, "power", 1));
        assertFalse(withTag.apply(new ItemStack(gem, 1, 0)));
        assertTrue(withTag.apply(CraftTweakerMC.getItemStack(tagged(gem, "power", 1))));
        assertTrue(CraftTweakerMC.getIngredient(stack(gem, 1, 5)).apply(five));
    }

    @Test
    void liquids() {
        Fluid oil = new Fluid("cttest_oil", null, null).setDensity(800).setTemperature(350).setViscosity(3000).setLuminosity(4).setGaseous(true);
        ILiquidStack liquid = CraftTweakerMC.getILiquidStack(new FluidStack(oil, 500));
        assertEquals(List.of(800, 350, 3000, 4), List.of(liquid.getDensity(), liquid.getTemperature(), liquid.getViscosity(), liquid.getLuminosity()));
        assertTrue(liquid.isGaseous());
        assertSame(oil, liquid.getDefinition().getInternal());
        assertSame(oil, CraftTweakerMC.getFluid(liquid.getDefinition()));
        assertEquals("<liquid:cttest_oil>", liquid.toCommandString());
        assertTrue(liquid.matches(liquid.withAmount(600)));
        assertFalse(liquid.matches(liquid.withAmount(400)));
        assertTrue(liquid.contains(liquid));
        assertFalse(liquid.contains(stack(gem, 1, 0)));
        assertFalse(liquid.matches(stack(gem, 1, 0)));
        assertTrue(liquid.or(stack(gem, 1, 0)).matches(liquid));
        assertThrows(UnsupportedOperationException.class, () -> liquid.marked("x"));
        assertTrue(liquid.hasNewTransformers());
        assertSame(Items.BUCKET, CraftTweakerMC.getItemStack(liquid.applyNewTransform(stack(Items.WATER_BUCKET, 1, 0))).getItem());
        assertNull(liquid.applyNewTransform(stack(gem, 1, 0)));
    }

    @Test
    void theWildcardOfAnOreStackIsAskedNotTheScripts() {
        assertTrue(CraftTweakerMC.matches(stack(gem, 1, 4), new ItemStack(gem, 9, OreDictionary.WILDCARD_VALUE)));
        assertFalse(CraftTweakerMC.matches(stack(gem, 1, 4), new ItemStack(gem, 9, OreDictionary.WILDCARD_VALUE), false));
        assertFalse(CraftTweakerMC.matches(stack(gem, 1, 4), new ItemStack(gem, 1, 5)));
        assertTrue(CraftTweakerMC.matchesExact(stack(gem, 1, OreDictionary.WILDCARD_VALUE), new ItemStack(gem, 1, 5)));
    }

    /** An add-on's call links only when every CraftTweaker type in its signature is moved to the shim with the class it calls. */
    @Test
    void everyTypeInASignatureIsPartOfTheBridge() throws Exception {
        Set<String> moved = LibraryBridges.KNOWN.stream().filter(b -> "crafttweaker1122".equals(b.configKey())).map(b -> b.apiRoot()).collect(Collectors.toSet());
        Set<String> missing = new TreeSet<>();
        String shim = "legacyconnector.v1_12_2.crafttweaker.";
        for (String name : moved) {
            for (var method : Class.forName("legacyconnector.v1_12_2." + name.replace('/', '.'), false, getClass().getClassLoader()).getMethods()) {
                if (method.getName().startsWith("mcc$")) continue;
                for (Class<?> type : java.util.stream.Stream.concat(java.util.stream.Stream.of(method.getReturnType()), java.util.stream.Stream.of(method.getParameterTypes())).toList()) {
                    while (type.isArray()) type = type.getComponentType();
                    if (type.getName().startsWith(shim) && !moved.contains(type.getName().substring("legacyconnector.v1_12_2.".length()).replace('.', '/'))) missing.add(type.getName());
                }
            }
        }
        assertEquals(Set.of(), missing);
    }
}
