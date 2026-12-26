package org.kylebeep.legacyconnector.v1_6_4.bridge;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import legacyconnector.v1_6_4.cpw.mods.fml.common.IDispenseHandler;
import legacyconnector.v1_6_4.cpw.mods.fml.common.IDispenserHandler;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.level.block.DispenserBlock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What a dispenser does before 1.5's behaviour registry: ModLoader (1.0 to 1.2.5) and FML (1.3.2, 1.4.7) asked the mods for every item it was about to
 * throw ({@code BaseMod.dispenseEntity}, {@code GameRegistry.registerDispenserHandler}). The dispenser itself is the modern one: the mixin
 * {@code DispenserLegacyHandlersMixin} asks here before it runs the item's own behaviour.
 */
public final class Dispense164 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dispense164");
    private static final List<IDispenserHandler> HANDLERS = new CopyOnWriteArrayList<>();

    private Dispense164() {}

    public static void register(IDispenserHandler handler) {
        if (handler != null) HANDLERS.add(handler);
    }

    public static void register(IDispenseHandler handler) {
        if (handler == null) return;
        register((IDispenserHandler) (x, y, z, xVel, zVel, world, item, random, entX, entY, entZ) ->
                handler.dispense((double) x, (double) y, (double) z, xVel, zVel, world, item, random, entX, entY, entZ));
    }

    /** FML's {@code GameRegistry.tryDispense}: the first answer above -1. A handler that throws has no say. */
    public static int tryDispense(World world, int x, int y, int z, int xVel, int zVel, ItemStack item, Random random, double entX, double entY, double entZ) {
        for (IDispenserHandler handler : HANDLERS) {
            try {
                int answer = handler.dispense(x, y, z, xVel, zVel, world, item, random, entX, entY, entZ);
                if (answer > -1) return answer;
            } catch (RuntimeException | LinkageError e) {
                LOG.error("The dispenser handler {} failed", handler.getClass().getName(), e);
            }
        }
        return -1;
    }

    /** What the dispenser's slot holds afterwards; {@code usual} is the item's own behaviour, for an item no mod claims. */
    public static net.minecraft.world.item.ItemStack dispense(BlockSource source, net.minecraft.world.item.ItemStack stack,
            Supplier<net.minecraft.world.item.ItemStack> usual) {
        if (HANDLERS.isEmpty() || stack.isEmpty()) return usual.get();
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        BlockPos pos = source.getPos();
        World world = World.mcc$wrap(source.getLevel());
        // the old dispensers only faced sideways; one that faces up or down gives no sideways direction
        int answer = tryDispense(world, pos.getX(), pos.getY(), pos.getZ(), facing.getStepX(), facing.getStepZ(), ItemStack.mcc$wrap(stack), world.rand,
                pos.getX() + facing.getStepX() * 0.6D + 0.5D, pos.getY() + facing.getStepY() * 0.6D + 0.5D, pos.getZ() + facing.getStepZ() * 0.6D + 0.5D);
        if (answer < 0) return stack.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : usual.get();
        if (answer == 0) return new DefaultDispenseItemBehavior().dispense(source, stack);
        if (answer == 1) stack.shrink(1);
        world.playAuxSFX(2000, pos.getX(), pos.getY(), pos.getZ(), facing.getStepX() + 1 + (facing.getStepZ() + 1) * 3);
        return stack;
    }
}
