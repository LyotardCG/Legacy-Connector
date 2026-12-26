package betaplayermod;

import legacyconnector.vb1_7_3.net.minecraft.client.Minecraft;
import legacyconnector.vb1_7_3.net.minecraft.client.util.Session;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.ClientPlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** A Beta mod's own player class, for {@code PlayerClassNameB173Test}. */
public class FlyingPlayer extends ClientPlayerEntity {
    public FlyingPlayer(Minecraft minecraft, World world, Session session, int dimension) {
        super(minecraft, world, session, dimension);
    }
}
