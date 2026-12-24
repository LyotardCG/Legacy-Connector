package org.kylepitcock.legacyconnector.v1_7_10.adapter;

import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylepitcock.legacyconnector.core.crossversion.Hybrid;

/**
 * A 1.7.10 hybrid tile entity in another version's block entity ({@link Hybrid.Hosted}): a 1.12.2 add-on's own block whose tile extends a
 * 1.7.10 mod's tile (Incorporeal's shrine on 1.7.10 Botania's {@code TileMod}). A 1.7.10 host at the same position, in no chunk, runs it the
 * way every 1.7.10 tile runs: its world and coordinates, {@code updateEntity}, its NBT, its description packet. The outer block entity is
 * the one in the world and hands each of these over; 1.7.10 lookups at that position reach this host ({@code TileEntityBridge}).
 */
public final class ForeignHost1710 implements Hybrid.Hosted {
    private final LegacyBlockEntity host;

    private ForeignHost1710(LegacyBlockEntity host) {
        this.host = host;
    }

    private static final ThreadLocal<Boolean> BUILDING = new ThreadLocal<>();

    /** A host is being built for another version's block (its state is no block of the 1.7.10 host type, which it never joins: it is in no chunk). */
    public static boolean building() {
        return BUILDING.get() != null;
    }

    /** Hosts {@code tile} at {@code outer}'s position. */
    public static ForeignHost1710 of(BlockEntity outer, TileEntity tile) {
        LegacyBlockEntity host;
        BUILDING.set(Boolean.TRUE);
        try {
            host = new LegacyBlockEntity(outer.getBlockPos(), outer.getBlockState());
        } finally {
            BUILDING.remove();
        }
        if (outer.getLevel() != null) host.setLevel(outer.getLevel());
        host.replaceLegacy(tile);
        return new ForeignHost1710(host);
    }

    /** The 1.7.10 host behind a modern block entity that hosts a 1.7.10 hybrid tile, or null. */
    public static LegacyBlockEntity hostIn(BlockEntity be) {
        return be instanceof Hybrid.Outer outer && outer.mcc$hosted() instanceof ForeignHost1710 f ? f.host : null;
    }

    @Override
    public Object tile() {
        return host.legacy();
    }

    @Override
    public Object host() {
        return host;
    }

    @Override
    public void setLevel(Object level) {
        host.setLevel((Level) level);
    }

    @Override
    public void tick() {
        host.tick();
    }

    @Override
    public Object save(Object registries) {
        CompoundTag tag = new CompoundTag();
        host.saveAdditional(tag);
        return tag;
    }

    @Override
    public void load(Object tag, Object registries) {
        host.load((CompoundTag) tag);
    }

    @Override
    public Object updateTag(Object registries) {
        return host.getUpdateTag();
    }

    @Override
    public void deliver(Object tag, Object registries) {
        host.handleUpdateTag((CompoundTag) tag);
    }

    @Override
    public void removed() {
        host.setRemoved();
    }

    @Override
    public void chunkUnloaded() {
        host.onChunkUnloaded();
    }
}
