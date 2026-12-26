package org.kylebeep.legacyconnector;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;

/** Starts the game's registries for a unit test. Without the list of mods the first test of a run fails, and with it every later one that needs a block. */
public final class GameForTests {
    private GameForTests() {}

    public static void boot() {
        try {
            var dist = FMLLoader.class.getDeclaredField("dist");
            dist.setAccessible(true);
            dist.set(null, Dist.CLIENT);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        states();
    }

    /** Numbers the states of all blocks as the loader does when it closes the registries, which no unit test does; also after a test added single ones itself. */
    static void states() {
        var numbers = net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY;
        if (numbers.size() > 20000 && numbers.byId(0) == net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()) return;
        clearStates();
        for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) block.getStateDefinition().getPossibleStates().forEach(numbers::add);
    }

    static void clearStates() {
        var numbers = net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY;
        try {
            var clear = numbers.getClass().getDeclaredMethod("clear");
            clear.setAccessible(true);
            clear.invoke(numbers);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Gives NeoForge's own attributes a value, which every living entity asks for; for tests that construct a mob. */
    public static void living() {
        entities();
        try {
            var holder = net.neoforged.neoforge.registries.DeferredHolder.class.getDeclaredField("holder");
            holder.setAccessible(true);
            for (var attribute : List.of(net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED, net.neoforged.neoforge.common.NeoForgeMod.NAMETAG_DISTANCE,
                    net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT)) {
                if (holder.get(attribute) == null) {
                    holder.set(attribute, net.minecraft.core.Holder.direct(new net.minecraft.world.entity.ai.attributes.RangedAttribute("test", 1.0D, 0.0D, 1024.0D)));
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Gives the game's empty fluid type a value, which every new entity asks for: NeoForge registers it with its mod, which no unit test loads. */
    public static void entities() {
        boot();
        try {
            var holder = net.neoforged.neoforge.registries.DeferredHolder.class.getDeclaredField("holder");
            holder.setAccessible(true);
            var empty = net.neoforged.neoforge.common.NeoForgeMod.EMPTY_TYPE;
            if (holder.get(empty) == null) {
                holder.set(empty, net.minecraft.core.Holder.direct(new net.neoforged.neoforge.fluids.FluidType(net.neoforged.neoforge.fluids.FluidType.Properties.create())));
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
