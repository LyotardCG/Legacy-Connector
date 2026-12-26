package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import net.minecraft.client.renderer.block.model.BlockModelDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ForeignMultipartsTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static boolean readable(Block block, String when) {
        var context = new BlockModelDefinition.Context();
        context.setDefinition(block.getStateDefinition());
        var file = BlockModelDefinition.fromJsonElement(context, JsonParser.parseString(
                "{\"multipart\":[{\"apply\":{\"model\":\"a:post\"}},{\"when\":" + when + ",\"apply\":{\"model\":\"a:side\"}}]}"));
        assertTrue(file.isMultiPart());
        return ForeignMultiparts.readable(file, block.getStateDefinition());
    }

    /** The old file names a property (a fence's north, a pane's unquoted north) or a value the block's one number property does not have. */
    @Test
    void onlyConditionsOfTheBlocksOwnStatesAreReadable() {
        assertTrue(readable(Blocks.WHEAT, "{\"age\":\"7\"}"));
        assertTrue(readable(Blocks.OAK_FENCE, "{\"north\":\"true\"}"));
        assertFalse(readable(Blocks.WHEAT, "{\"north\":\"true\"}"));
        assertFalse(readable(Blocks.WHEAT, "{\"north\":true}"));
        assertFalse(readable(Blocks.WHEAT, "{\"OR\":[{\"age\":\"1\"},{\"up\":\"true\"}]}"));
        assertFalse(readable(Blocks.WHEAT, "{\"age\":\"12\"}"));
    }
}
