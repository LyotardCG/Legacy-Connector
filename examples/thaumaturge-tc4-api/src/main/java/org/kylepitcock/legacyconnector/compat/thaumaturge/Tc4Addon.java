package org.kylepitcock.legacyconnector.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylepitcock.legacyconnector.api.LegacyAddon;
import org.kylepitcock.legacyconnector.api.LegacyCapabilities;
import org.kylepitcock.legacyconnector.compat.thaumcraft.Tc4Aspects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;

/**
 * Legacy Connector add-on of the Thaumaturge provider: exposes 1.7.10 tiles that implement Thaumcraft 4's
 * {@code IEssentiaTransport} (essentia tubes, jars, alembics and every add-on machine built on them) as Thaumaturge's essentia
 * transport capability, so native tubes and containers connect to them.
 */
public final class Tc4Addon implements LegacyAddon {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Thaumcraft4");

    @Override
    public void registerCapabilities(LegacyCapabilities capabilities) {
        if (!(ThaumcraftApi.internalMethods instanceof NativeMethods1710)) return;
        capabilities.forAnyTile(EssentiaCapabilities.TRANSPORT, (tile, side, host) ->
                tile instanceof thaumcraft.api.aspects.IEssentiaTransport legacy ? new LegacyTransport(legacy) : null);
    }

    @Override
    public void onLegacyModsDiscovered() {
        Tc4Internals.populate();
    }

    @Override
    public void onLegacyLoadComplete() {
        if (ThaumcraftApi.internalMethods instanceof NativeMethods1710) NativeMethods1710.report();
    }

    private static ForgeDirection legacy(Direction d) {
        return d == null ? ForgeDirection.UNKNOWN : switch (d) {
            case DOWN -> ForgeDirection.DOWN;
            case UP -> ForgeDirection.UP;
            case NORTH -> ForgeDirection.NORTH;
            case SOUTH -> ForgeDirection.SOUTH;
            case WEST -> ForgeDirection.WEST;
            case EAST -> ForgeDirection.EAST;
        };
    }

    private static Aspect aspect(Holder<IAspect> holder) {
        return holder == null ? null : NativeMethods1710.aspect(holder.value());
    }

    private static Holder<IAspect> holder(Aspect aspect) {
        if (aspect == null) return null;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        HolderLookup.Provider access = server != null ? server.registryAccess() : null;
        if (access == null) return null;
        var mapped = new java.util.LinkedHashMap<String, Integer>();
        Tc4Aspects.add(mapped, aspect.getTag(), 1);
        if (mapped.size() != 1) return null; // a dropped compound aspect has no single native aspect
        var key = net.minecraft.resources.ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(mapped.keySet().iterator().next()));
        return access.lookupOrThrow(IAspect.REGISTRY_KEY).get(key).orElse(null);
    }

    /** A Thaumcraft 4 essentia tile as Thaumaturge's transport. Reads the legacy tile on every call. */
    private record LegacyTransport(thaumcraft.api.aspects.IEssentiaTransport tile) implements IEssentiaTransport {
        @Override public int addEssentia(Holder<IAspect> a, int amount, Direction side) { return tile.addEssentia(aspect(a), amount, legacy(side)); }
        @Override public int takeEssentia(Holder<IAspect> a, int amount, Direction side) { return tile.takeEssentia(aspect(a), amount, legacy(side)); }
        @Override public Holder<IAspect> getEssentiaType(Direction side) { return holder(tile.getEssentiaType(legacy(side))); }
        @Override public int getEssentiaAmount(Direction side) { return tile.getEssentiaAmount(legacy(side)); }
        @Override public void setSuction(Holder<IAspect> a, int amount) { tile.setSuction(aspect(a), amount); }
        @Override public Holder<IAspect> getSuctionType(Direction side) { return holder(tile.getSuctionType(legacy(side))); }
        @Override public int getSuctionAmount(Direction side) { return tile.getSuctionAmount(legacy(side)); }
        @Override public int getMinimumSuction() { return tile.getMinimumSuction(); }
        @Override public boolean canOutputTo(Direction side) { return tile.canOutputTo(legacy(side)); }
        @Override public boolean canInputFrom(Direction side) { return tile.canInputFrom(legacy(side)); }
        @Override public boolean isConnectable(Direction side) { return tile.isConnectable(legacy(side)); }
    }
}
