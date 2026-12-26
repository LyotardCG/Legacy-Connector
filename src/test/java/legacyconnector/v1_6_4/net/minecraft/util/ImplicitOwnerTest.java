package legacyconnector.v1_6_4.net.minecraft.util;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoadController;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.v1_7_10.LegacyModContainer1710;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;

/**
 * A block or item of the id era that its mod never registers (it only wrote its item into {@code Item.itemsList}) belongs to the mod whose
 * phase constructed it, as FML 1.4.7-1.6.4 gave the id to the active mod. Several modules of one jar share a package, so the class's package
 * cannot tell them apart: the first module in discovery order took every module's blocks, and the order changed from launch to launch.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class ImplicitOwnerTest {
    private static final IdRegistry.Resolver NO_OBJECTS = new IdRegistry.Resolver() {
        public Object block(String n) { return null; }
        public Object item(String n) { return null; }
        public Object biome(String f) { return null; }
        public Object potion(String f) { return null; }
        public Object enchantment(String f) { return null; }
    };

    /** A module's block class, in the package every module's main class shares. */
    static class ModuleBlock extends Block {
        ModuleBlock() {
            super(Material.rock);
        }
    }

    private static LegacyModRecord record(String id) {
        JsonObject meta = new JsonObject();
        meta.addProperty("modernId", id.toLowerCase(java.util.Locale.ROOT));
        meta.addProperty("version", "1.0");
        return new LegacyModRecord("1.4.7", id, "legacyconnector.v1_6_4.net.minecraft.util.Main" + id, null, null, meta);
    }

    @AfterAll
    static void leaveNoTables() {
        Ids.forgetForTest();
    }

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @BeforeEach
    void freshTables() {
        Ids.useForTest(IdRegistry.vanilla(NO_OBJECTS).logTo(s -> {}), new Block[IdRegistry.Kind.BLOCK.size], new Item[IdRegistry.Kind.ITEM.size]);
    }

    @AfterEach
    void noActiveMod() {
        LoadController.mcc$setActive(null);
    }

    @Test
    void aBlockBelongsToTheModWhosePhaseConstructedIt() {
        LegacyModRecord core = record("Core");
        LegacyModRecord factory = record("Factory");
        LoadController.mcc$setActive(new LegacyModContainer1710(core));
        ModuleBlock coreBlock = new ModuleBlock();
        Ids.claimBlock(coreBlock, 950);
        LoadController.mcc$setActive(new LegacyModContainer1710(factory));
        ModuleBlock factoryBlock = new ModuleBlock();
        Ids.claimBlock(factoryBlock, 951);
        LoadController.mcc$setActive(null);
        assertSame(core, BlockBridge.implicitOwner(coreBlock));
        assertSame(factory, BlockBridge.implicitOwner(factoryBlock), "same class and package, another module's phase");
    }

    @Test
    void aShimClassBlockMadeOutsideAnyPhaseHasNoOwner() {
        Block plain = new Block(Material.rock) {};
        Ids.claimBlock(plain, 952);
        assertNull(BlockBridge.implicitOwner(plain), "its class names no mod package");
    }
}
