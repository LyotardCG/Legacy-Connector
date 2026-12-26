package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.Test;

/** Baked models written against 1.8 Forge, asked through 1.12's methods, and the other way round. */
class Models18Test {
    /** The members both forms share. */
    private abstract static class Base implements IBakedModel {
        @Override public boolean isAmbientOcclusion() { return false; }
        @Override public boolean isGui3d() { return false; }
        @Override public boolean isBuiltInRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleTexture() { return null; }
    }

    private static final List<BakedQuad> GENERAL = new java.util.ArrayList<>(), FACE = new java.util.LinkedList<>();

    private static class Old extends Base {
        @Override public List<BakedQuad> getFaceQuads(EnumFacing side) { return side == EnumFacing.UP ? FACE : List.of(); }
        @Override public List<BakedQuad> getGeneralQuads() { return GENERAL; }
    }

    private static final class OldSmart extends Base implements ISmartBlockModel, ISmartItemModel {
        final IBakedModel answer = new Old();
        @Override public List<BakedQuad> getFaceQuads(EnumFacing side) { return List.of(); }
        @Override public List<BakedQuad> getGeneralQuads() { return List.of(); }
        @Override public IBakedModel handleBlockState(IBlockState state) { return answer; }
        @Override public IBakedModel handleItemState(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) { return answer; }
    }

    private static final class New extends Base {
        @Override public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) { return side == null ? GENERAL : FACE; }
    }

    private static IBlockState state() {
        return (IBlockState) java.lang.reflect.Proxy.newProxyInstance(Models18Test.class.getClassLoader(), new Class<?>[] {IBlockState.class}, (p, m, a) -> null);
    }

    @Test void anOldModelAnswersGetQuads() {
        assertSame(GENERAL, new Old().getQuads(null, null, 0));
        assertSame(FACE, new Old().getQuads(null, EnumFacing.UP, 0));
        assertNotSame(FACE, new Old().getQuads(null, EnumFacing.DOWN, 0));
        assertSame(GENERAL, new IFlexibleBakedModel.Wrapper(new Old(), null).getQuads(null, null, 0));
    }

    @Test void aNewModelAnswersTheOldMethods() {
        assertSame(GENERAL, new New().getGeneralQuads());
        assertSame(FACE, new New().getFaceQuads(EnumFacing.UP));
    }

    @Test void aSmartModelChoosesByStateAndStack() {
        OldSmart smart = new OldSmart();
        assertSame(GENERAL, smart.getQuads(state(), null, 0));
        assertTrue(smart.getQuads(null, null, 0).isEmpty());
        assertSame(smart.answer, smart.getOverrides().handleItemState(smart, null, null, null));
        assertSame(legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemOverrideList.NONE, new Old().getOverrides());
    }
}
