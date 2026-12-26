package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

class SolidFacesTest {
    private record Answers(Boolean side, boolean torch) implements SolidFaces {
        @Override
        public Boolean mcc$sideSolid(BlockState state, BlockGetter getter, BlockPos pos, Direction face) {
            return side == null ? null : side && face == Direction.NORTH;
        }

        @Override
        public boolean mcc$torchOnTop(BlockState state, BlockGetter getter, BlockPos pos) {
            return torch;
        }

        boolean at(Direction face, SupportType type) {
            return mcc$supports(null, null, BlockPos.ZERO, face, type);
        }
    }

    @Test
    void aSolidSideCarriesEverythingAndNoOtherSideDoes() {
        Answers a = new Answers(true, false);
        for (SupportType type : SupportType.values()) {
            assertTrue(a.at(Direction.NORTH, type));
            assertFalse(a.at(Direction.UP, type));
        }
    }

    @Test
    void aTorchTopCarriesWhatNeedsTheMiddleOnly() {
        for (Answers a : new Answers[] {new Answers(null, true), new Answers(false, true)}) {
            for (Direction face : Direction.values()) {
                for (SupportType type : SupportType.values()) assertEquals(face == Direction.UP && type == SupportType.CENTER, a.at(face, type));
            }
        }
        assertFalse(new Answers(null, false).at(Direction.UP, SupportType.CENTER));
    }
}
