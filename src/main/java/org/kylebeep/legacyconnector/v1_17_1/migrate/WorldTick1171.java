package org.kylebeep.legacyconnector.v1_17_1.migrate;

import java.util.function.BooleanSupplier;
import legacyconnector.v1_20_1.net.minecraftforge.event.TickEvent;
import net.minecraft.world.level.Level;
import net.neoforged.fml.LogicalSide;

/**
 * Forge 25 to 37's {@code TickEvent.WorldTickEvent} (1.13.2 to 1.17.1). Forge posted it for the server's levels only; Forge 38 (1.18) began to post it for
 * the client's level too. Mods of these versions tick their own client data from {@code ClientTickEvent}, so a client level's event ran that twice. The class
 * extends the newer event: one post reaches the listeners of both, and a client level's event, which is the newer class itself, only the newer ones.
 */
public class WorldTick1171 extends TickEvent.LevelTickEvent {
    /** The field's name before 1.19. */
    public final Level world;

    public WorldTick1171(LogicalSide side, Phase phase, Level world) {
        this(side, phase, world, () -> true);
    }

    public WorldTick1171(LogicalSide side, Phase phase, Level world, BooleanSupplier haveTime) {
        super(side, phase, world, haveTime);
        this.world = world;
    }

    /** The event of one phase of a level's tick, for the mods of every version. */
    public static TickEvent.LevelTickEvent of(LogicalSide side, TickEvent.Phase phase, Level level, BooleanSupplier haveTime) {
        return side == LogicalSide.SERVER ? new WorldTick1171(side, phase, level, haveTime) : new TickEvent.LevelTickEvent(side, phase, level, haveTime);
    }
}
