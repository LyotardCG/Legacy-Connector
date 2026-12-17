package legacyconnector.v1_12_2.net.minecraft.entity.monster;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelSkeleton;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIBase;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SkeletonCombatState1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Skeleton extends AbstractSkeleton {
        private boolean attacking;

        Skeleton() { super((World) null); }
        @Override public SoundEvent getStepSound() { return null; }
        @Override public void setSwingingArms(boolean value) { attacking = value; }
        @Override public boolean isSwingingArms() { return attacking; }
    }

    @Test
    void meleeTaskPublishesAttackStateAndClearsItOnReset() throws Exception {
        var skeleton = new Skeleton();
        var field = AbstractSkeleton.class.getDeclaredField("aiAttackOnCollide");
        field.setAccessible(true);
        var task = (EntityAIBase) field.get(skeleton);
        assertFalse(skeleton.isSwingingArms());
        task.startExecuting();
        assertTrue(skeleton.isSwingingArms());
        task.resetTask();
        assertFalse(skeleton.isSwingingArms());
    }

    @Test
    void modelRaisesArmsFromLegacyStateWithoutNativeMobAggression() {
        var skeleton = new Skeleton();
        var model = new ModelSkeleton();
        skeleton.setSwingingArms(true);
        model.setRotationAngles(0, 0, 0, 0, 0, 0.0625F, skeleton);
        assertEquals(-(float) Math.PI / 2, model.bipedRightArm.rotateAngleX, 0.0001F);
        assertEquals(-(float) Math.PI / 2, model.bipedLeftArm.rotateAngleX, 0.0001F);
        skeleton.setSwingingArms(false);
        model.setRotationAngles(0, 0, 0, 0, 0, 0.0625F, skeleton);
        assertEquals(0, model.bipedRightArm.rotateAngleX, 0.0001F);
    }
}