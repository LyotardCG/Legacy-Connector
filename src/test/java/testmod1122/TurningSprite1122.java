package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.resources.data.AnimationFrame;
import legacyconnector.v1_12_2.net.minecraft.client.resources.data.AnimationMetadataSection;

/** A sprite class of a mod that redraws itself; the pictures it would send to the atlas are kept. */
public class TurningSprite1122 extends TextureAtlasSprite {
    public final List<int[]> sent = new ArrayList<>();
    public int ticks;
    public boolean broken;

    public TurningSprite1122(String name, boolean blend, int time, int... colors) {
        super(name);
        width = height = 1;
        List<AnimationFrame> frames = new ArrayList<>();
        for (int i = 0; i < colors.length; i++) {
            framesTextureData.add(new int[][] {{colors[i]}});
            frames.add(new AnimationFrame(i, -1));
        }
        animationMetadata = new AnimationMetadataSection(frames, 1, 1, time, blend);
    }

    @Override
    public void updateAnimation() {
        ticks++;
        if (broken) throw new IllegalStateException("no compass");
        super.updateAnimation();
    }

    @Override
    public void mcc$upload(int[][] levels) {
        sent.add(levels[0].clone());
    }
}
