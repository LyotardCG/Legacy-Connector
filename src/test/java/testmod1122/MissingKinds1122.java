package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockBarrier;
import legacyconnector.v1_12_2.net.minecraft.block.BlockBrewingStand;
import legacyconnector.v1_12_2.net.minecraft.block.BlockCommandBlock;
import legacyconnector.v1_12_2.net.minecraft.block.BlockGlazedTerracotta;
import legacyconnector.v1_12_2.net.minecraft.block.BlockHay;
import legacyconnector.v1_12_2.net.minecraft.block.BlockMelon;
import legacyconnector.v1_12_2.net.minecraft.block.BlockNetherBrick;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedFlower;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneOre;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSeaLantern;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSoulSand;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStructureVoid;
import legacyconnector.v1_12_2.net.minecraft.block.BlockYellowFlower;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor;

/** A mod's blocks of the 1.12.2 kinds the layer had no class for. */
public final class MissingKinds1122 {
    private MissingKinds1122() {}

    public static class Barrier extends BlockBarrier {}
    public static class Stand extends BlockBrewingStand {}
    public static class Hay extends BlockHay {}
    public static class Melon extends BlockMelon {}
    public static class Brick extends BlockNetherBrick {}
    public static class Red extends BlockRedFlower {}
    public static class Yellow extends BlockYellowFlower {}
    public static class Sand extends BlockSoulSand {}
    public static class Nothing extends BlockStructureVoid {}

    public static class Command extends BlockCommandBlock {
        public Command() { super(MapColor.BROWN); }
    }

    public static class Glazed extends BlockGlazedTerracotta {
        public Glazed() { super(EnumDyeColor.LIGHT_BLUE); }
    }

    public static class Ore extends BlockRedstoneOre {
        public Ore() { super(true); }
    }

    public static class Lantern extends BlockSeaLantern {
        public Lantern() { super(Material.GLASS); }
    }
}
