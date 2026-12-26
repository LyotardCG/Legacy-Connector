package legacyconnector.vb1_7_3.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.synth.Synth;
import org.kylebeep.legacyconnector.vb1_7_3.*;

/** Beta's chunk: an id written over itself changed nothing; id and other metadata took the block away and added it again. */
class SameBlockWritesB173Test {
    @BeforeAll static void bootstrap()throws Exception {
        var dist=net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");dist.setAccessible(true);dist.set(null,net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();VanillaB173.init();
    }
    private static BlockState hosted()throws Exception {
        var block=(LegacyB173Block)Synth.blank(LegacyB173Block.class.getName());
        var properties=net.minecraft.world.level.block.state.BlockBehaviour.class.getDeclaredField("properties");properties.setAccessible(true);
        properties.set(block,net.minecraft.world.level.block.state.BlockBehaviour.Properties.of());
        var definition=new StateDefinition.Builder<Block,BlockState>(block).add(LegacyB173Block.META).create(Block::defaultBlockState,BlockState::new);
        for(var e:Map.of("stateDefinition",definition,"defaultBlockState",definition.any()).entrySet()){var f=Block.class.getDeclaredField(e.getKey());f.setAccessible(true);f.set(block,e.getValue());}
        return definition.any().setValue(LegacyB173Block.META,0);
    }
    @Test void onlyOtherMetadataOfTheSameHostedBlockAddsItAgain()throws Exception {
        var a=hosted();var b=hosted();var a3=a.setValue(LegacyB173Block.META,3);
        assertSame(a.getBlock(),LegacyB173Block.placedAgain(a,a3));
        assertNull(LegacyB173Block.placedAgain(a,a));
        assertNull(LegacyB173Block.placedAgain(a,b.setValue(LegacyB173Block.META,3)));
        assertNull(LegacyB173Block.placedAgain(Blocks.STONE.defaultBlockState(),a));
        assertNull(LegacyB173Block.placedAgain(Blocks.RED_WOOL.defaultBlockState(),Blocks.BLUE_WOOL.defaultBlockState()));
    }
    @Test void anIdOverItselfKeepsTheBlock(){
        assertTrue(World.keepsBlock(Blocks.RED_WOOL.defaultBlockState(),35));
        assertFalse(World.keepsBlock(Blocks.RED_WOOL.defaultBlockState(),1));
        assertFalse(World.keepsBlock(Blocks.AIR.defaultBlockState(),0));
        assertFalse(World.keepsBlock(Blocks.WATER.defaultBlockState(),9));
    }
}
