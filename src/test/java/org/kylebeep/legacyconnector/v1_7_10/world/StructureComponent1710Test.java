package org.kylebeep.legacyconnector.v1_7_10.world;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureBoundingBox;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureComponent;
import org.junit.jupiter.api.Test;

/** 1.7.10's {@code StructureComponent(int)} gives a piece no direction (-1): where it puts a block is a place in the world (Starminer's stars, #106). */
class StructureComponent1710Test {
    private static final class Piece extends StructureComponent {
        Piece(int direction) {
            super(3);
            boundingBox = new StructureBoundingBox(100, 60, 200, 140, 90, 240);
            if (direction >= 0) coordBaseMode = direction;
        }

        int[] at(int x, int y, int z) {
            return new int[] {getXWithOffset(x, z), getYWithOffset(y), getZWithOffset(x, z)};
        }

        @Override
        public void writeStructureToNBT(NBTTagCompound tag) {}

        @Override
        public void readStructureFromNBT(NBTTagCompound tag) {}

        @Override
        public boolean addComponentParts(World world, Random random, StructureBoundingBox box) {
            return true;
        }

        @Override
        public void buildComponent(StructureComponent component, List pieces, Random random) {}
    }

    @Test
    void aPieceWithoutADirectionUsesPlacesInTheWorld() {
        assertArrayEquals(new int[] {120, 75, 220}, new Piece(-1).at(120, 75, 220));
    }

    @Test
    void aPieceWithOneCountsFromItsBox() {
        assertArrayEquals(new int[] {105, 62, 207}, new Piece(0).at(5, 2, 7));
    }
}
