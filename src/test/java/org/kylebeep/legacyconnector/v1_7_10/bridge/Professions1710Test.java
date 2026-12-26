package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.VillagerRegistry;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.entity.LegacyProfessions;
import org.kylebeep.legacyconnector.core.pack.GeneratedTranslations;

/** Professions by number of 1.7.10 (and older) mods: the modern profession, its trades, its skin; also of an id whose skin never came. */
class Professions1710Test {
    private static final int WIZARD = 190, PLAIN = 191, LATE = 192;
    private static final List<Integer> asked = new ArrayList<>();

    @BeforeAll
    static void register() throws Exception {
        EnchantmentRules1710Test.bootstrap();
        ((MappedRegistry<?>) BuiltInRegistries.VILLAGER_PROFESSION).unfreeze();
        VillagerRegistry registry = VillagerRegistry.instance();
        registry.registerVillagerSkin(WIZARD, new ResourceLocation("magic", "textures/models/villager_wizard.png"));
        registry.registerVillagerId(WIZARD);
        registry.registerVillagerId(PLAIN);
        registry.registerVillagerId(LATE);
        registry.registerVillagerSkin(LATE, new ResourceLocation("magic", "textures/models/moon_golem.png"));
        registry.registerVillageTradeHandler(WIZARD, (villager, list, random) -> {
            asked.add(villager.getProfession());
            if (villager.getProfession() == WIZARD) list.add(new MerchantRecipe(new ItemStack(Items.emerald, 3), new ItemStack(Items.book, 1), new ItemStack(Items.diamond, 2)));
        });
    }

    private static Int2ObjectOpenHashMap<List<VillagerTrades.ItemListing>> trades(VillagerProfession profession) throws Exception {
        var levels = new Int2ObjectOpenHashMap<List<VillagerTrades.ItemListing>>();
        for (int level = 1; level <= 5; level++) levels.put(level, new ArrayList<>());
        var onTrades = VillagerBridge.class.getDeclaredMethod("onTrades", VillagerTradesEvent.class);
        onTrades.setAccessible(true);
        onTrades.invoke(null, new VillagerTradesEvent(levels, profession));
        return levels;
    }

    private static Map<String, Supplier<byte[]>> files() throws Exception {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        var contribute = LegacyProfessions.class.getDeclaredMethod("contribute", PackType.class, Map.class);
        contribute.setAccessible(true);
        contribute.invoke(null, PackType.CLIENT_RESOURCES, out);
        return out;
    }

    @Test
    void aNumberIsAProfessionInTheMinecraftNamespace() {
        VillagerProfession wizard = VillagerBridge.professionOf(WIZARD);
        assertEquals("minecraft:villager_190", BuiltInRegistries.VILLAGER_PROFESSION.getKey(wizard).toString());
        assertEquals(WIZARD, VillagerBridge.idOf(wizard));
        assertTrue(LegacyProfessions.contains(wizard));
        assertTrue(VillagerRegistry.getRegisteredVillagers().containsAll(List.of(0, 1, 2, 3, 4, WIZARD, PLAIN, LATE)));
        assertFalse(LegacyProfessions.contains(VillagerProfession.FARMER));
    }

    @Test
    void theHandlersTradesAreOfferedByTheirOwnProfessionOnly() throws Exception {
        asked.clear();
        var levels = trades(VillagerBridge.professionOf(WIZARD));
        assertEquals(List.of(WIZARD), asked);
        assertEquals(1, levels.get(1).size());
        var offer = levels.get(1).get(0).getOffer(null, RandomSource.create(1));
        assertEquals(net.minecraft.world.item.Items.EMERALD, offer.getBaseCostA().getItem());
        assertEquals(3, offer.getBaseCostA().getCount());
        assertEquals(net.minecraft.world.item.Items.BOOK, offer.getCostB().getItem());
        assertEquals(net.minecraft.world.item.Items.DIAMOND, offer.getResult().getItem());
        assertEquals(2, offer.getResult().getCount());
        for (var other : List.of(VillagerBridge.professionOf(PLAIN), VillagerProfession.FARMER, VillagerProfession.NONE, VillagerProfession.CARTOGRAPHER)) {
            assertTrue(trades(other).values().stream().allMatch(List::isEmpty), other.name());
        }
    }

    @Test
    void theSkinIsFoundByNumberAlsoWhenItComesAfterTheId() {
        ResourceLocation fallback = new ResourceLocation("textures/entity/villager/villager.png");
        assertEquals("magic:textures/models/villager_wizard.png", VillagerRegistry.getVillagerSkin(WIZARD, fallback).toString());
        assertEquals("magic", VillagerRegistry.getVillagerSkin(LATE, fallback).getResourceDomain());
        assertSame(fallback, VillagerRegistry.getVillagerSkin(PLAIN, fallback));
        assertTrue(LegacyProfessions.wearsLegacySkin(VillagerBridge.professionOf(WIZARD)));
        assertTrue(LegacyProfessions.wearsLegacySkin(VillagerBridge.professionOf(LATE)));
        assertFalse(LegacyProfessions.wearsLegacySkin(VillagerBridge.professionOf(PLAIN)));
        assertEquals("Wizard", GeneratedTranslations.get("en_us", "entity.minecraft.villager.villager_190"));
        assertEquals("Moon Golem", GeneratedTranslations.get("en_us", "entity.minecraft.villager.villager_192"));
        assertEquals("Villager", GeneratedTranslations.get("en_us", "entity.minecraft.villager.villager_191"));
    }

    @Test
    void aProfessionWithoutATextureHasAnEmptyLayerNotAMissingOne() throws Exception {
        var files = files();
        String layer = "assets/minecraft/textures/entity/villager/profession/villager_";
        assertTrue(files.containsKey(layer + WIZARD + ".png.mcmeta"), "a whole skin hides the biome's hat");
        assertFalse(files.containsKey(layer + PLAIN + ".png.mcmeta"));
        for (String empty : List.of(layer + PLAIN, layer.replace("/villager/", "/zombie_villager/") + WIZARD)) {
            try (NativeImage image = NativeImage.read(files.get(empty + ".png").get())) {
                assertEquals(64, image.getWidth());
                assertEquals(64, image.getHeight());
                for (int i = 0; i < 64 * 64; i++) assertEquals(0, image.getPixelRGBA(i % 64, i / 64) >>> 24);
            }
        }
    }
}
