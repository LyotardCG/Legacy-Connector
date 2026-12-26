package legacyconnector.vb1_7_3.net.minecraft.entity.mob;

import legacyconnector.vb1_7_3.net.minecraft.entity.LivingEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.Monster;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta 1.7.3 {@code EntitySlime}: a cube of size 1, 2 or 4 (kept in data slot 16) that hops, hurts by touch and splits into four of half the
 * size. A slime of the game is seen through it: its size is the native one, and the native slime keeps its own behaviour and its natural
 * spawning. The behaviour below is for a mod's subclass, which runs its own code.
 */
public class SlimeEntity extends LivingEntity implements Monster {
    public float stretch;
    public float lastStretch;
    private int ticksUntilJump;

    public SlimeEntity(World world) {
        super(world);
        texture = "/mob/slime.png";
        int size = 1 << random.nextInt(3);
        standingEyeHeight = 0.0F;
        ticksUntilJump = random.nextInt(20) + 10;
        setSize(size);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(16, (byte) 1);
    }

    /** Beta's {@code setSlimeSize}: the box is 0.6 blocks a size, the health its square. */
    public void setSize(int size) {
        dataTracker.set(16, (byte) size);
        setBoundingBoxSpacing(0.6F * size, 0.6F * size);
        health = size * size;
        setPosition(x, y, z);
        if (mcc$modern instanceof net.minecraft.world.entity.monster.Slime slime) slime.setSize(size, true);
    }

    public int getSize() {
        return mcc$modern instanceof net.minecraft.world.entity.monster.Slime slime ? slime.getSize() : dataTracker.getByte(16);
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("Size", getSize() - 1);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        setSize(nbt.getInt("Size") + 1);
    }

    @Override
    public void tick() {
        lastStretch = stretch;
        boolean landedBefore = onGround;
        super.tick();
        if (onGround && !landedBefore) {
            int size = getSize();
            for (int i = 0; i < size * 8; i++) {
                float angle = random.nextFloat() * (float) Math.PI * 2.0F;
                float spread = random.nextFloat() * 0.5F + 0.5F;
                float dx = (float) Math.sin(angle) * size * 0.5F * spread, dz = (float) Math.cos(angle) * size * 0.5F * spread;
                world.addParticle("slime", x + dx, boundingBox.minY, z + dz, 0.0, 0.0, 0.0);
            }
            if (size > 2) world.playSound(this, "mob.slime", getSoundVolume(), mcc$pitch() / 0.8F);
            stretch = -0.5F;
        }
        stretch *= 0.6F;
    }

    private float mcc$pitch() {
        return (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F;
    }

    /** Hops every 10 to 29 ticks, three times as often with a player within 16 blocks, which it turns to. */
    @Override
    protected void tickLiving() {
        mcc$tryDespawn();
        PlayerEntity player = world.getClosestPlayer(this, 16.0);
        if (player != null) lookAt(player, 10.0F, 20.0F);
        if (onGround && ticksUntilJump-- <= 0) {
            ticksUntilJump = random.nextInt(20) + 10;
            if (player != null) ticksUntilJump /= 3;
            jumping = true;
            if (getSize() > 1) world.playSound(this, "mob.slime", getSoundVolume(), mcc$pitch() * 0.8F);
            stretch = 1.0F;
            sidewaysSpeed = 1.0F - random.nextFloat() * 2.0F;
            forwardSpeed = getSize();
        } else {
            jumping = false;
            if (onGround) sidewaysSpeed = forwardSpeed = 0.0F;
        }
    }

    /** A killed slime larger than 1 leaves four of half its size. The native slime a view stands for splits by itself. */
    @Override
    public void markDead() {
        int size = getSize();
        boolean nativeSlime = mcc$modern instanceof net.minecraft.world.entity.monster.Slime;
        if (!nativeSlime && world != null && !world.isRemote && size > 1 && health == 0) {
            for (int i = 0; i < 4; i++) {
                float dx = (i % 2 - 0.5F) * size / 4.0F, dz = (i / 2 - 0.5F) * size / 4.0F;
                SlimeEntity part = new SlimeEntity(world);
                part.setSize(size / 2);
                part.setPositionAndAnglesKeepPrevAngles(x + dx, y + 0.5, z + dz, random.nextFloat() * 360.0F, 0.0F);
                world.spawnEntity(part);
            }
        }
        super.markDead();
    }

    @Override
    public void onPlayerInteraction(PlayerEntity player) {
        int size = getSize();
        if (size > 1 && canSee(player) && getDistance(player) < 0.6 * size && player.damage(this, size))
            world.playSound(this, "mob.slimeattack", 1.0F, mcc$pitch());
    }

    @Override
    protected String getHurtSound() {
        return "mob.slime";
    }

    @Override
    protected String getDeathSound() {
        return "mob.slime";
    }

    /** Slimeballs from the smallest only. */
    @Override
    protected int getDroppedItemId() {
        return getSize() == 1 ? 341 : 0;
    }

    /** One of ten tries, in one chunk of ten, below y 16. */
    @Override
    public boolean canSpawn() {
        var chunk = world.getChunkFromPos((int) Math.floor(x), (int) Math.floor(z));
        return (getSize() == 1 || world.difficulty > 0) && random.nextInt(10) == 0
                && chunk.getSlimeRandom(987234911L).nextInt(10) == 0 && y < 16.0;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }
}
