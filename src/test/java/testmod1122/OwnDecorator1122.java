package testmod1122;

import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeDecorator;

/** A mod biome whose decorator takes its time: the chunks it was asked for and the ones it did. */
public class OwnDecorator1122 extends Biome {
    public final Set<BlockPos> done = ConcurrentHashMap.newKeySet();
    /** Counted down as the first chunk is under way. */
    public final CountDownLatch underWay = new CountDownLatch(1);
    /** The first chunk goes on when this is open, or after a while. */
    public final CountDownLatch goOn = new CountDownLatch(1);

    public OwnDecorator1122() {
        super(new BiomeProperties("Own"));
        decorator = new BiomeDecorator() {
            @Override
            public void genDecorations(Biome biome, World world, Random random) {
                underWay.countDown();
                try {
                    goOn.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                done.add(chunkPos);
            }
        };
    }
}
