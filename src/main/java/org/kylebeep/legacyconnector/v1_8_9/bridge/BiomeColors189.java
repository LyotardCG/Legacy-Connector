package org.kylebeep.legacyconnector.v1_8_9.bridge;

import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;

/** {@code BiomeGenBase.color} of 1.8's own biomes: the colour biome maps draw them in ({@code setColor} in the class's static block, by biome number). */
public final class BiomeColors189 {
    private static final int[] COLORS = {
            0x000070, 0x8DB360, 0xFA9418, 0x606060, 0x056621, 0x0B6659, 0x07F9B2, 0x0000FF, 0xFF0000, 0x8080FF,
            0x9090A0, 0xA0A0FF, 0xFFFFFF, 0xA0A0A0, 0xFF00FF, 0xA000FF, 0xFADE55, 0xD25F12, 0x22551C, 0x163933,
            0x72789A, 0x537B09, 0x2C4205, 0x628B17, 0x000030, 0xA2A284, 0xFAF0C0, 0x307444, 0x1F5F32, 0x40511A,
            0x31554A, 0x243F36, 0x596651, 0x454F3E, 0x507050, 0xBDB25F, 0xA79D64, 0xD94515, 0xB09765, 0xCA8C65};

    private BiomeColors189() {}

    /** The colour of a vanilla biome; a mutated one (number 128 and up) has its base's. 0 for the biomes 1.8 did not know, what an unset field held. */
    public static int vanilla(Biome biome) {
        var name = biome.getRegistryName();
        if (name == null || !"minecraft".equals(name.getNamespace())) return 0;
        return byId(Biome.getIdForBiome(biome));
    }

    static int byId(int id) {
        int base = id & 127;
        return id >= 0 && id < 256 && base < COLORS.length ? COLORS[base] : 0;
    }
}
