package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Forge 28's and 31's {@code GetCollisionBoxesEvent}. Both still had the class and {@code ForgeEventFactory.gatherCollisionBoxes}, but none of their patches
 * to Minecraft called it (Forge 36 removed both), so a handler never ran. It is not posted here either.
 */
public class LegacyCollisionBoxes1152 extends LevelEvent {
    private final Entity entity;
    private final AABB aabb;
    private final List<AABB> collisionBoxesList;

    public LegacyCollisionBoxes1152(Level level, Entity entity, AABB aabb, List<AABB> collisionBoxesList) {
        super(level);
        this.entity = entity;
        this.aabb = aabb;
        this.collisionBoxesList = collisionBoxesList;
    }

    public Entity getEntity() {
        return entity;
    }

    public AABB getAabb() {
        return aabb;
    }

    public List<AABB> getCollisionBoxesList() {
        return collisionBoxesList;
    }

    /** Forge 31's {@code WorldEvent.getWorld()}. */
    public net.minecraft.world.level.LevelAccessor getWorld() {
        return getLevel();
    }
}
