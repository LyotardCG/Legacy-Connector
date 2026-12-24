package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.16's sign lines ({@link SignText1165}): the front's unfiltered lines, the array a copy. */
class SignText1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void linesAreTheFrontsUnfilteredLines() throws Exception {
        SignBlockEntity sign = new SignBlockEntity(BlockPos.ZERO, Blocks.OAK_SIGN.defaultBlockState());
        // no level: set the front text without the block update (SignBlockEntity.setText notifies the level)
        var front = sign.getClass().getDeclaredField("frontText");
        front.setAccessible(true);
        front.set(sign, sign.getFrontText().setMessage(1, Component.literal("second")));
        Component[] lines = SignText1165.messages(sign);
        assertEquals(4, lines.length);
        assertEquals("second", lines[1].getString());
        assertEquals("second", SignText1165.getMessage(sign, 1).getString());
        assertEquals("", SignText1165.getMessage(sign, 0).getString());
        lines[2] = Component.literal("changed");
        assertEquals("", SignText1165.getMessage(sign, 2).getString(), "the array is a copy");
        assertNotSame(SignText1165.messages(sign), SignText1165.messages(sign));
    }
}
