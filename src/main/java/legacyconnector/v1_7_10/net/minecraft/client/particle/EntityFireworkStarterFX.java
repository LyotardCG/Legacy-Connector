package legacyconnector.v1_7_10.net.minecraft.client.particle;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * The invisible particle that sets a rocket's explosions off, one every other tick: mods add one to the effect renderer for a firework without a rocket. The sounds, flashes
 * and sparks of the tag are the modern game's ({@code World.makeFireworks}: its own starter particle works through the explosions at the same pace, twinkle included), so
 * this one hands them over on its first tick and then only lives as long as 1.7.10's did.
 */
public class EntityFireworkStarterFX extends EntityFX {
    private int fireworkAge;
    private final EffectRenderer theEffectRenderer;
    private NBTTagList fireworkExplosions;
    boolean twinkle;
    private NBTTagCompound mcc$tag;

    public EntityFireworkStarterFX(World world, double x, double y, double z, double motionX, double motionY, double motionZ, EffectRenderer effects, NBTTagCompound tag) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        setVelocity(motionX, motionY, motionZ);
        this.theEffectRenderer = effects;
        this.particleMaxAge = 8;
        if (tag == null) return;
        this.fireworkExplosions = tag.getTagList("Explosions", 10);
        if (fireworkExplosions.tagCount() == 0) {
            this.fireworkExplosions = null;
            return;
        }
        this.mcc$tag = tag;
        this.particleMaxAge = fireworkExplosions.tagCount() * 2 - 1;
        for (int i = 0; i < fireworkExplosions.tagCount(); i++) {
            if (fireworkExplosions.getCompoundTagAt(i).getBoolean("Flicker")) {
                this.twinkle = true;
                this.particleMaxAge += 15;
                break;
            }
        }
    }

    /** Nothing of its own to see. */
    @Override
    public void renderParticle(Tessellator t, float partialTicks, float rx, float rxz, float rz, float ryz, float rxy) {
    }

    @Override
    public void onUpdate() {
        if (fireworkAge == 0 && fireworkExplosions != null) {
            mcc$get$worldObj(this).makeFireworks(mcc$x(), mcc$y(), mcc$z(), mcc$get$motionX(this), mcc$get$motionY(this), mcc$get$motionZ(this), mcc$tag);
        }
        if (++fireworkAge > particleMaxAge) setDead();
    }

    @Override
    public int getFXLayer() {
        return 0;
    }
}
