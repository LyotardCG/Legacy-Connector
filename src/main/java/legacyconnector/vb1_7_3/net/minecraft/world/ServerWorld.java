package legacyconnector.vb1_7_3.net.minecraft.world;

/** Beta's {@code WorldServer}: the world of a server level, which also finds entities by their network id. */
public class ServerWorld extends World {
    /** The server this world belongs to. */
    public legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer server = legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer.mcc$instance();

    ServerWorld(net.minecraft.server.level.ServerLevel level) { super(level); }

    /** Beta's {@code getEntityByID}: the entity with that network id, or null. */
    public legacyconnector.vb1_7_3.net.minecraft.entity.Entity getEntity(int id) {
        return org.kylebeep.legacyconnector.vb1_7_3.EntityViewsB173.wrap(mcc$level().getEntity(id));
    }
}
