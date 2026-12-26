package legacyconnector.v1_12_2.net.minecraft.client.audio;

import legacyconnector.v1_12_2.net.minecraft.client.entity.EntityPlayerSP;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** The wind around a gliding player: louder and higher with its speed, faded in over the second second, over when it lands or dies. */
public class ElytraSound extends MovingSound {
    private final EntityPlayerSP player;
    private int time;

    public ElytraSound(EntityPlayerSP player) {
        super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.PLAYERS);
        this.player = player;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = 0.1F;
    }

    @Override
    public void update() {
        time++;
        if (EntityPlayerSP.mcc$get$isDead(player) || time > 20 && !player.isElytraFlying()) {
            donePlaying = true;
            return;
        }
        xPosF = (float) EntityPlayerSP.mcc$get$posX(player);
        yPosF = (float) EntityPlayerSP.mcc$get$posY(player);
        zPosF = (float) EntityPlayerSP.mcc$get$posZ(player);
        double x = EntityPlayerSP.mcc$get$motionX(player), y = EntityPlayerSP.mcc$get$motionY(player), z = EntityPlayerSP.mcc$get$motionZ(player);
        float speed = MathHelper.sqrt(x * x + z * z + y * y);
        float half = speed / 2.0F;
        volume = speed >= 0.01 ? MathHelper.clamp(half * half, 0.0F, 1.0F) : 0.0F;
        if (time < 20) {
            volume = 0.0F;
        } else if (time < 40) {
            volume = (float) (volume * ((time - 20) / 20.0));
        }
        pitch = volume > 0.8F ? 1.0F + (volume - 0.8F) : 1.0F;
    }
}
