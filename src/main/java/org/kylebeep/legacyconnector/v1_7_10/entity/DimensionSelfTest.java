package org.kylebeep.legacyconnector.v1_7_10.entity;

import org.kylebeep.legacyconnector.core.flags.Flags;
import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyDimensions;
import org.kylebeep.legacyconnector.core.DimensionTestSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development check ({@code -Dlegacyconnector.entitySelfTest=true}): generates a 5x5 chunk area of every mod dimension and
 * reports its blocks by namespace. A dimension of only air is not counted as generated ({@link DimensionTestSummary}).
 */
public final class DimensionSelfTest {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/DimensionTest");

    private DimensionSelfTest() {}

    public static void register() {
        if (!org.kylebeep.legacyconnector.core.flags.SelfTests.on("dimensions")) return;
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> run(e.getServer()));
    }

    private static void run(MinecraftServer server) {
        var dims = DimensionManager.mcc$modDimensions();
        if (dims.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        var summary = new DimensionTestSummary();
        for (int id : dims.keySet()) {
            ServerLevel level = server.getLevel(LegacyDimensions.levelKey(id));
            if (level != null && LegacyDimensions.emptyPlaceholder(level)) {
                summary.placeholder(LegacyDimensions.label(id));
                continue;
            }
            if (level == null) {
                summary.tested(LegacyDimensions.label(id), 0, "no level");
                sb.append("\n  dimension ").append(id).append(": no level");
                continue;
            }
            Map<String, Integer> byNamespace = new TreeMap<>();
            int solid = 0;
            long start = System.nanoTime();
            try {
                for (int cx = -2; cx <= 2; cx++) {
                    for (int cz = -2; cz <= 2; cz++) {
                        var chunk = level.getChunk(cx, cz);
                        for (int x = 0; x < 16; x += 2) {
                            for (int z = 0; z < 16; z += 2) {
                                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                                for (int y = Math.max(0, top - 3); y < Math.min(255, top + 2); y++) {
                                    BlockState state = chunk.getBlockState(new BlockPos(x, y, z));
                                    if (state.isAir()) continue;
                                    solid++;
                                    byNamespace.merge(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace(), 1, Integer::sum);
                                }
                            }
                        }
                    }
                }
                for (int[] col : new int[][] {{3, 3}, {9, 10}}) {
                    var chunk = level.getChunk(0, 0);
                    StringBuilder runs = new StringBuilder();
                    String last = null;
                    int from = 0;
                    for (int y = 0; y <= 256; y++) {
                        String name = y == 256 ? "end" : BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(new BlockPos(col[0], y, col[1])).getBlock()).getPath();
                        if (!name.equals(last)) {
                            if (last != null) runs.append(last).append(' ').append(from).append('-').append(y - 1).append(", ");
                            last = name;
                            from = y;
                        }
                    }
                    LOG.info("DIMENSION COLUMN {} at {},{}: {}", id, col[0], col[1], runs);
                }
                // a floating or roofed land has its surface elsewhere: any block counts before a dimension is called empty
                if (solid == 0) solid = anyBlocks(level);
                summary.tested(LegacyDimensions.label(id), solid, solid > 0 ? null : level.getChunkSource().getGenerator()
                        instanceof org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyChunkGenerator g ? g.mcc$emptyBecause() : "not the mod's generator");
                sb.append("\n  dimension ").append(id).append(" (").append(dims.get(id).getSimpleName()).append("): ").append(solid)
                        .append(" blocks near the surface ").append(byNamespace).append(" in ").append((System.nanoTime() - start) / 1_000_000)
                        .append(" ms; ").append(org.kylebeep.legacyconnector.v1_7_10.bridge.DimensionPhysics1710.describe(server.getLevel(
                                org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyDimensions.levelKey(id))));
            } catch (RuntimeException | LinkageError ex) {
                summary.tested(LegacyDimensions.label(id), 0, "generation threw " + ex);
                sb.append("\n  dimension ").append(id).append(": generation threw ").append(ex);
            }
        }
        // An entity sent there through the legacy API (what portals call for mobs and items).
        try {
            for (int id : dims.keySet()) {
                var target = org.kylebeep.legacyconnector.v1_7_10.bridge.DimensionBridge.level(server, id);
                if (target == null || LegacyDimensions.emptyPlaceholder(target)) continue;
                var item = new net.minecraft.world.entity.item.ItemEntity(server.overworld(), 0, 80, 0,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
                server.overworld().addFreshEntity(item);
                var view = org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(item);
                org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.travelToDimension(view, id);
                sb.append("\n  entity transfer to ").append(id).append(": ").append(item.isRemoved() ? "moved" : "stayed");
            }
        } catch (RuntimeException | LinkageError ex) {
            sb.append("\n  transfer threw ").append(ex);
        }
        LOG.info("DIMENSION SELF TEST: {}{}", summary.line(), sb);
    }

    /** The blocks of the tested area at any height. */
    private static int anyBlocks(ServerLevel level) {
        int found = 0;
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                for (var section : level.getChunk(cx, cz).getSections()) {
                    if (section.hasOnlyAir()) continue;
                    for (int i = 0; i < 4096; i++) if (!section.getBlockState(i & 15, i >> 8, i >> 4 & 15).isAir()) found++;
                }
            }
        }
        return found;
    }
}
