package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A player whose hands are the game's slots; what a click does is the test's. */
public class HandedPlayer extends EntityPlayer {
    public Runnable click;

    public HandedPlayer(World world) {
        super(world, null);
    }

    @Override
    public EnumActionResult interactOn(Entity entity, EnumHand hand) {
        click.run();
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }
}
