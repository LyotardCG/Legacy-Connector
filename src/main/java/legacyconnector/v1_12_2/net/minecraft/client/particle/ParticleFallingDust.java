package legacyconnector.v1_12_2.net.minecraft.client.particle;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFalling;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 falling dust (under loose sand): a grain of the given colour that turns as it sinks and lies still on the ground. */
public class ParticleFallingDust extends Particle {
    float oSize;
    final float rotSpeed;

    protected ParticleFallingDust(World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, float red, float green, float blue) {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, 0.0D, 0.0D, 0.0D);
        motionX = 0.0D;
        motionY = 0.0D;
        motionZ = 0.0D;
        particleRed = red;
        particleGreen = green;
        particleBlue = blue;
        particleScale *= 0.75F;
        particleScale *= 0.9F;
        oSize = particleScale;
        particleMaxAge = (int) (32.0D / (Math.random() * 0.8D + 0.2D));
        particleMaxAge = (int) (particleMaxAge * 0.9F);
        rotSpeed = ((float) Math.random() - 0.5F) * 0.1F;
        particleAngle = (float) Math.random() * ((float) Math.PI * 2F);
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity entityIn, float partialTicks, float rotationX, float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
        // grows to its size within a 32nd of its life
        particleScale = oSize * MathHelper.clamp((particleAge + partialTicks) / particleMaxAge * 32.0F, 0.0F, 1.0F);
        super.renderParticle(buffer, entityIn, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge++ >= particleMaxAge) setExpired();
        prevParticleAngle = particleAngle;
        particleAngle += (float) Math.PI * rotSpeed * 2.0F;
        if (onGround) prevParticleAngle = particleAngle = 0.0F;
        setParticleTextureIndex(7 - particleAge * 8 / particleMaxAge);
        move(motionX, motionY, motionZ);
        motionY = Math.max(motionY - 0.003F, -0.14F);
    }

    public static class Factory implements IParticleFactory {
        @Override
        public Particle createParticle(int particleID, World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeedIn, double ySpeedIn, double zSpeedIn,
                int... p_178902_15_) {
            IBlockState state = Block.getStateById(p_178902_15_[0]);
            boolean air = state.getBlock() == legacyconnector.v1_12_2.net.minecraft.init.Blocks.AIR;
            if (!air && state.getRenderType() == EnumBlockRenderType.INVISIBLE) return null;
            int color = state.getBlock() instanceof BlockFalling falling ? falling.getDustColor(state)
                    : Minecraft.getMinecraft().getBlockColors().getColor(state, worldIn, new BlockPos(xCoordIn, yCoordIn, zCoordIn));
            return new ParticleFallingDust(worldIn, xCoordIn, yCoordIn, zCoordIn, (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        }
    }
}
