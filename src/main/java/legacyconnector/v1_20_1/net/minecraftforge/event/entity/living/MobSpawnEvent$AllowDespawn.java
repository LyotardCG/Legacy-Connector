package legacyconnector.v1_20_1.net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/** Forge 1.20.1's despawn check event, posted from NeoForge's MobDespawnEvent ({@code Forge1201Events.onDespawn}); its result (ALLOW / DENY / DEFAULT) goes back to that event. */
public class MobSpawnEvent$AllowDespawn extends MobSpawnEvent {
    public MobSpawnEvent$AllowDespawn(Mob mob, ServerLevelAccessor level) {
        super(mob, level, mob.getX(), mob.getY(), mob.getZ());
    }

    // declared here too: translated calls name this class
    @Override
    public Mob getEntity() {
        return super.getEntity();
    }

    @Override
    public ServerLevelAccessor getLevel() {
        return super.getLevel();
    }
}
