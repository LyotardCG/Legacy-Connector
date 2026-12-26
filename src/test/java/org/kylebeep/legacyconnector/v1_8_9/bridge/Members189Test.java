package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockChest;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathPoint;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.FMLControlledNamespacedRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.PersistentRegistryManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.ClickingPlayer;
import testmod1122.CopyingPlayer;
import testmod1122.OldNodeProcessors;
import testmod1122.OldTile189;
import testmod1122.UsingPlayer;

/** Members of 1.8.9 the 1.12.2 shim has in another shape. */
class Members189Test {
    private static final String TABLE = "loader/src/main/resources/legacyconnector/forward/1.8.9/member-manual.tsv";
    private static final String SHIM = "legacyconnector/v1_12_2/";

    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static String link(String desc) {
        return desc.replaceAll("L(net/minecraft|mezz/jei)", "L" + SHIM + "$1");
    }

    private static Class<?> load(String internal) throws ClassNotFoundException {
        return Class.forName(internal.replace('/', '.'), false, Members189Test.class.getClassLoader());
    }

    /** The helpers and constants the table names in these classes and in the shim exist, public and static, with the table's descriptor. */
    @Test
    void whatTheTableNamesExists() throws Exception {
        List<String> missing = new ArrayList<>();
        int helpers = 0, constants = 0;
        for (String line : Files.readAllLines(Path.of(TABLE))) {
            String[] p = line.strip().split("\t");
            List<String[]> wanted = new ArrayList<>();
            int at = p[0].equals("S") ? 4 : p.length >= 8 && p[4].equals("static") ? 5 : -1;
            if (at > 0) wanted.add(new String[] {p[at], p[at + 1], p[at + 2]});
            if (p[0].equals("C")) for (String part : p) if (part.contains("#")) wanted.add(part.substring(part.indexOf(':') + 1).split("#"));
            for (String[] w : wanted) {
                if (!w[0].matches(".*/(State|Client)?(Ids|Members)189") && !w[0].startsWith(SHIM)) continue;
                helpers++;
                boolean found = false;
                for (var m : load(w[0]).getDeclaredMethods()) {
                    found |= m.getName().equals(w[1]) && Modifier.isPublic(m.getModifiers()) && Modifier.isStatic(m.getModifiers())
                            && org.objectweb.asm.Type.getMethodDescriptor(m).equals(link(w[2]));
                }
                if (!found) missing.add(w[0] + "." + w[1] + w[2]);
            }
            if (p[0].equals("G") && p.length >= 7 && p[4].equals("sfield") && (p[5].startsWith(SHIM) || p[5].contains("189"))) {
                constants++;
                try {
                    var f = load(p[5]).getDeclaredField(p[6]);
                    if (!Modifier.isStatic(f.getModifiers()) || !f.getType().descriptorString().equals(link(p[3]))) missing.add(p[5] + "." + p[6] + ":" + p[3]);
                } catch (NoSuchFieldException e) {
                    missing.add(p[5] + "." + p[6]);
                }
            }
        }
        assertTrue(helpers > 60 && constants > 12, helpers + " helpers, " + constants + " constants");
        assertEquals(List.of(), missing);
    }

    @Test
    void numbersOfPacketsAndSlots() {
        assertEquals(-256L, Members189.relative((byte) -2));
        assertEquals(EntityEquipmentSlot.MAINHAND, Members189.equipmentSlot(0));
        assertEquals(EntityEquipmentSlot.FEET, Members189.equipmentSlot(1));
        assertEquals(EntityEquipmentSlot.HEAD, Members189.equipmentSlot(4));
        assertEquals(BlockChest.Type.TRAP, Members189.chestType(1));
        assertEquals(BlockChest.Type.BASIC, Members189.chestType(0));
        assertEquals(BlockChest.Type.BASIC, Members189.chestType(2));
    }

    private static ItemStack stick() {
        return new ItemStack(Item.getByNameOrId("minecraft:stick"));
    }

    @Test
    void aHookOfAnItemFindsTheStackInTheHand() throws Exception {
        ItemStack held = stick(), passed = stick();
        ClickingPlayer p = ClickingPlayer.of(held);
        ItemStack[] seen = new ItemStack[2];
        Item item = new Item() {
            @Override
            public boolean itemInteractionForEntity(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
                    legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target, EnumHand hand) {
                seen[0] = stack;
                seen[1] = player.getHeldItem(hand);
                return true;
            }
        };
        assertTrue(Members189.itemInteraction(item, passed, p, null));
        assertSame(passed, seen[0]);
        assertSame(passed, seen[1]);
        assertSame(held, p.held);
        assertFalse(Members189.itemUseFirst(item, null, p, null, null, EnumFacing.UP, 0, 0, 0));
        assertSame(held, p.held);
    }

    /** {@code item.onItemUse} and {@code item.onItemRightClick} on another item work on the stack the caller passed. */
    @Test
    void aCallOnAnotherItemUsesThePassedStack() throws Exception {
        ItemStack held = stick(), passed = new ItemStack(Item.getByNameOrId("minecraft:apple"), 3);
        CopyingPlayer p = CopyingPlayer.of(held);
        Item item = new Item() {
            @Override
            public legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult onItemUse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
                    legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, EnumHand hand, EnumFacing facing,
                    float hitX, float hitY, float hitZ) {
                player.getHeldItem(hand).shrink(1);
                return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS;
            }

            @Override
            public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world,
                    legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, EnumHand hand) {
                ItemStack s = player.getHeldItem(hand);
                s.shrink(1);
                return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS,
                        s.isEmpty() ? new ItemStack(Item.getByNameOrId("minecraft:bowl")) : s);
            }
        };
        assertTrue(Members189.itemUse(item, passed, p, null, null, EnumFacing.UP, 0, 0, 0));
        assertEquals(2, passed.getCount());
        assertSame(passed, Members189.itemRightClick(item, passed, null, p));
        assertEquals(1, passed.getCount());
        assertSame(Item.getByNameOrId("minecraft:bowl"), Members189.itemRightClick(item, passed, null, p).getItem());
        assertSame(held.getItem(), p.held.getItem());
        assertEquals(1, p.held.getCount());
    }

    /** The slot hands out other objects than it was given: the caller's stack still gets what is left, and the player the held stack. */
    @Test
    void whatIsLeftOfAPassedStackGoesBackToIt() throws Exception {
        ItemStack held = new ItemStack(Item.getByNameOrId("minecraft:apple"), 5), passed = stick();
        passed.setCount(3);
        CopyingPlayer p = CopyingPlayer.of(held);
        Item shrinks = new Item() {
            @Override
            public boolean itemInteractionForEntity(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
                    legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target, EnumHand hand) {
                player.getHeldItem(hand).shrink(1);
                return true;
            }
        };
        assertTrue(Members189.itemInteraction(shrinks, passed, p, null));
        assertEquals(2, passed.getCount());
        assertSame(held.getItem(), p.held.getItem());
        assertEquals(5, p.held.getCount());
        passed.setCount(1);
        assertTrue(Members189.itemInteraction(shrinks, passed, p, null));
        assertTrue(passed.isEmpty());
        assertEquals(5, p.held.getCount());
        // a stack of another item the hook put there is the slot's
        Item swaps = new Item() {
            @Override
            public boolean itemInteractionForEntity(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
                    legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target, EnumHand hand) {
                player.setHeldItem(hand, new ItemStack(Item.getByNameOrId("minecraft:bowl")));
                return true;
            }
        };
        assertTrue(Members189.itemInteraction(swaps, stick(), p, null));
        assertSame(Item.getByNameOrId("minecraft:bowl"), p.held.getItem());
    }

    /** An item that uses its stack up in the right click, for a creative and for a survival player. */
    @Test
    void aRightClickThatUsesTheStackUp() throws Exception {
        class Manager extends legacyconnector.v1_12_2.net.minecraft.server.management.PlayerInteractionManager {
            Manager() {
                super((World) null);
            }

            legacyconnector.v1_12_2.net.minecraft.world.GameType type;

            @Override
            public legacyconnector.v1_12_2.net.minecraft.world.GameType getGameType() {
                return type;
            }

            @Override
            public boolean isCreative() {
                return type == legacyconnector.v1_12_2.net.minecraft.world.GameType.CREATIVE;
            }
        }
        Item eats = new Item() {
            @Override
            public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world,
                    legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, EnumHand hand) {
                ItemStack s = player.getHeldItem(hand);
                s.shrink(1);
                return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS, s);
            }
        };
        Manager manager = new Manager();
        ItemStack stack = new ItemStack(eats);
        ClickingPlayer p = UsingPlayer.of(stack);
        manager.type = legacyconnector.v1_12_2.net.minecraft.world.GameType.SPECTATOR;
        assertFalse(Members189.tryUseItem(manager, p, null, stack));
        assertEquals(1, stack.getCount());
        manager.type = legacyconnector.v1_12_2.net.minecraft.world.GameType.CREATIVE;
        assertTrue(Members189.tryUseItem(manager, p, null, stack));
        assertFalse(p.held.isEmpty(), "a creative player keeps the stack");
        assertEquals(1, p.held.getCount());
        manager.type = legacyconnector.v1_12_2.net.minecraft.world.GameType.SURVIVAL;
        assertTrue(Members189.tryUseItem(manager, p, null, p.held));
        assertTrue(p.held.isEmpty());
        ItemStack held = stick(), idle = new ItemStack(new Item() {
            @Override
            public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world,
                    legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, EnumHand hand) {
                return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.PASS, player.getHeldItem(hand));
            }
        });
        p.held = held;
        assertFalse(Members189.tryUseItem(manager, p, null, idle));
        assertSame(held, p.held);
    }

    @Test
    void aSectionsStatesAsChars() {
        ExtendedBlockStorage section = new ExtendedBlockStorage(0, false);
        var stone = Blocks.STONE.getDefaultState();
        section.set(3, 2, 1, stone);
        char c = at(section, 3, 2, 1);
        assertTrue(c >> 4 > 0);
        assertSame(Blocks.STONE, StateIds189.BLOCK_STATE_IDS.getByValue(c).getBlock());
        assertEquals(c, StateIds189.BLOCK_STATE_IDS.get(stone));
        assertEquals(0, at(section, 0, 0, 0));
        assertSame(StateIds189.data(section), StateIds189.data(section), "read in a loop, the array is not made for each block");
        section.set(3, 2, 1, Blocks.AIR.getDefaultState());
        assertEquals(0, at(section, 3, 2, 1));
        assertSame(Blocks.AIR, StateIds189.BLOCK_STATE_IDS.getByValue(0).getBlock());
        assertNull(StateIds189.BLOCK_STATE_IDS.getByValue(-1));
        assertNull(StateIds189.BLOCK_STATE_IDS.getByValue(0x7FFFFFF0));
        assertTrue(StateIds189.BLOCK_STATE_IDS.size() > c);
    }

    private static char at(ExtendedBlockStorage section, int x, int y, int z) {
        return StateIds189.data(section)[y << 8 | z << 4 | x];
    }

    @Test
    void aPathProcessorOfEitherAgeIsAsked() {
        // the path finder asks the 1.8 forms
        var now = new OldNodeProcessors.Of1122();
        assertSame(OldNodeProcessors.START, now.getPathPointTo(null));
        assertEquals(7, now.findPathOptions(new PathPoint[1], null, OldNodeProcessors.START, null, 1));
        assertFalse(Modifier.isAbstract(method("getPathNodeType", 4).getModifiers()));
        assertFalse(Modifier.isAbstract(method("getPathNodeType", 10).getModifiers()), "a 1.8 processor has no node types");
        // 1.12's own classes keep declaring 1.12's methods, which mods' mixins and reflection name
        assertDoesNotThrow(() -> legacyconnector.v1_12_2.net.minecraft.pathfinding.WalkNodeProcessor.class.getDeclaredMethod("getStart"));
        assertDoesNotThrow(() -> legacyconnector.v1_12_2.net.minecraft.pathfinding.SwimNodeProcessor.class.getDeclaredMethod("getStart"));
    }

    private static java.lang.reflect.Method method(String name, int args) {
        for (var m : legacyconnector.v1_12_2.net.minecraft.pathfinding.NodeProcessor.class.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args) return m;
        }
        throw new AssertionError(name + " with " + args + " arguments");
    }

    @Test
    void aTilesPacketOfEitherAgeIsAsked() {
        OldTile189 old = new OldTile189();
        assertNull(old.mcc$getDescriptionPacket());
        OldTile189.Of1122 now = new OldTile189.Of1122();
        assertSame(now.packet, now.mcc$getDescriptionPacket());
    }

    @Test
    void aUniqueIdentifierIsReadFromAString() {
        var id = new GameRegistry.UniqueIdentifier("somemod:thing");
        assertEquals("somemod", id.modId);
        assertEquals("thing", id.name);
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> new GameRegistry.UniqueIdentifier("thing"));
        assertThrows(NullPointerException.class, () -> Members189.generateWorld(0, 0, null, null, null));
    }

    /** Objects of a mod's own class, which only this registry knows. */
    private static class Spell {
    }

    private static class FireSpell extends Spell {
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void aRegistryOfAModsOwnObjects() {
        List<Integer> added = new ArrayList<>();
        ResourceLocation none = new ResourceLocation("somemod", "none"), fire = new ResourceLocation("somemod", "fire"), ice = new ResourceLocation("somemod", "ice");
        FMLControlledNamespacedRegistry r = PersistentRegistryManager.createRegistry(new ResourceLocation("somemod", "spells"), Spell.class, none, 4, 2, false,
                (FMLControlledNamespacedRegistry.AddCallback<Spell>) (spell, id) -> added.add(id));
        Spell a = new Spell(), b = new FireSpell(), c = new Spell();
        r.register(-1, none, a);
        r.register(2, fire, b);
        assertEquals(List.of(2, 3), added);
        assertSame(b, Members189.registryObject(r, fire));
        assertNull(r.getRaw(100));
        assertEquals(-1, r.getId(ice));
        assertSame(b, r.getObjectById(3));
        assertEquals(3, r.getIDForObject(b));
        assertEquals(fire, r.getNameForObject(b));
        assertSame(a, Members189.registryObject(r, ice), "a name nobody has gives the default object");
        assertSame(a, r.getObjectById(100));
        assertEquals(-1, r.getIDForObject(c));
        assertEquals(List.of(a, b), StreamSupport.stream(r.spliterator(), false).toList());
        r.register(-1, fire, b);
        assertThrows(IllegalArgumentException.class, () -> r.register(-1, fire, c));
        assertThrows(IllegalArgumentException.class, () -> r.register(-1, ice, b));
        assertThrows(IllegalArgumentException.class, () -> r.register(-1, ice, "no spell"));
        r.register(-1, ice, c);
        assertThrows(RuntimeException.class, () -> r.register(-1, new ResourceLocation("somemod", "fifth"), new Spell()));
        assertThrows(IllegalArgumentException.class, () -> PersistentRegistryManager.createRegistry(new ResourceLocation("somemod", "more"), FireSpell.class, null, 9, 0, false));
    }
}
