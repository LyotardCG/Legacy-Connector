package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.NonNullList;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ItemAbilities;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Harvest1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ToolType1165;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyCreativeModeTab1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Tabs1192;

/**
 * An item class with a method that names a client class, on a dedicated server: the JVM refuses to list its methods, and the overrides the layer asks for
 * (tool types, creative tab contents) must be found all the same.
 */
class OwnMethods1201Test {
    private static final String ITEM = "testentries.ClientMethodItem1201";
    private static final String REFUSED = "testentries.ServerRefusedType1201";

    /** Defines the item class itself and refuses the client class with the dist cleaner's exception. */
    private static final class ServerLoader extends ClassLoader {
        ServerLoader() {
            super(OwnMethods1201Test.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.equals(REFUSED)) throw new RuntimeException("Attempted to load class " + name + " for invalid dist DEDICATED_SERVER");
            if (!name.equals(ITEM)) return super.loadClass(name, resolve);
            synchronized (getClassLoadingLock(name)) {
                Class<?> done = findLoadedClass(name);
                if (done != null) return done;
                try (InputStream in = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                    byte[] bytes = in.readAllBytes();
                    return defineClass(name, bytes, 0, bytes.length);
                } catch (java.io.IOException e) {
                    throw new ClassNotFoundException(name, e);
                }
            }
        }
    }

    private static Item item;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // an instance without a constructor run: the item registry is frozen here
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        item = (Item) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(new ServerLoader().loadClass(ITEM));
    }

    @Test
    void theClassCannotBeReflectedHere() {
        assertThrows(RuntimeException.class, () -> item.getClass().getDeclaredMethods());
        assertThrows(RuntimeException.class, () -> item.getClass().getDeclaredMethod("getToolTypes", ItemStack.class));
    }

    @Test
    void oneMethodResolvesAlone() {
        assertNotNull(OwnMethods1201.declared(item.getClass(), "getToolTypes", Set.class, ItemStack.class));
        assertNull(OwnMethods1201.declared(item.getClass(), "getToolTypes", Set.class), "other parameters");
        assertNull(OwnMethods1201.resolved(item.getClass(), "getDescriptionId", MethodType.methodType(String.class)), "inherited, not its own");
    }

    @Test
    void theNearestDeclaringClassIsFound() {
        OwnMethods1201.Own own = OwnMethods1201.nearest(item.getClass(), OwnMethods1201::belowTheGame, "getToolTypes", Set.class, ItemStack.class);
        assertNotNull(own);
        assertEquals(item.getClass(), own.owner());
        assertNull(OwnMethods1201.nearest(item.getClass(), OwnMethods1201::belowTheGame, "getDescriptionId", String.class), "the game's own");
        assertEquals(Item.class, OwnMethods1201.nearest(item.getClass(), c -> true, "getDescriptionId", String.class).owner());
        assertNull(OwnMethods1201.nearest(item.getClass(), c -> true, "getToolTypes", int.class, ItemStack.class), "another answer");
    }

    @Test
    void theDurabilityHookIsFound() {
        assertThrows(RuntimeException.class, () -> item.getClass().getMethod("isDamageable", ItemStack.class));
        assertEquals(item.getClass(), LegacyDurability1201.declaredBy(item.getClass()));
        assertNull(LegacyDurability1201.declaredBy(Item.class), "the default of the game's own item");
        assertNull(LegacyDurability1201.declaredBy(Items.IRON_SWORD.getClass()));
    }

    @Test
    void theHitAndTheEyeHeightOfAPoseAreFound() {
        assertEquals(item.getClass(), WeaponWear1201.declaring(item.getClass()));
        assertTrue(OldBody1201.ownPoseEyes(item.getClass()));
        assertFalse(OldBody1201.ownPoseEyes(Item.class));
    }

    @Test
    void toolTypesAnswerDigAbilities() {
        assertTrue(Harvest1165.canPerformAction(item, ItemStack.EMPTY, ItemAbilities.PICKAXE_DIG));
        assertFalse(Harvest1165.canPerformAction(item, ItemStack.EMPTY, ItemAbilities.AXE_DIG));
        assertEquals(Set.of(ToolType1165.PICKAXE), Harvest1165.getToolTypes(item, ItemStack.EMPTY));
    }

    @Test
    void creativeTabOverridesAreAsked() {
        NonNullList<ItemStack> items = NonNullList.create();
        Tabs1192.dispatchFill(item, LegacyCreativeModeTab1192.TAB_MISC, items);
        assertEquals(List.of(Items.STICK, Items.STONE), items.stream().map(ItemStack::getItem).toList());
        assertTrue(Tabs1192.dispatchAllowedIn(item, LegacyCreativeModeTab1192.TAB_TOOLS), "a protected override under 1.16's name");
        assertEquals(List.of(LegacyCreativeModeTab1192.TAB_MISC), List.copyOf(Tabs1192.dispatchCreativeTabs(item)));
    }
}
