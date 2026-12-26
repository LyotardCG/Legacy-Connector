package legacyconnector.v1_12_2.net.minecraft.client.renderer.debug;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;

/** 1.12.2 overlay of the block updates of the last 200 ticks: the modern renderer of that name keeps and draws them. */
public class DebugRendererNeighborsUpdate implements DebugRenderer.IDebugRenderer {
    DebugRendererNeighborsUpdate(Minecraft minecraftIn) {
    }

    public void addUpdate(long worldTime, BlockPos pos) {
        var modern = DebugRenderer.mcc$modern();
        if (modern != null && modern.neighborsUpdateRenderer instanceof net.minecraft.client.renderer.debug.NeighborsUpdateRenderer r) {
            r.addUpdate(worldTime, new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ()));
        }
    }

    @Override
    public void render(float partialTicks, long finishTimeNano) {
        DebugRenderer.mcc$draw(d -> d.neighborsUpdateRenderer);
    }
}
