package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapLike;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Where the mobs a biome lists under a mod's own category go. */
class MobCategoryNames1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static JsonElement json(String text) {
        return JsonParser.parseString(text.replace('\'', '"'));
    }

    private static MapLike<JsonElement> map(String text) {
        return JsonOps.INSTANCE.getMap(json(text)).getOrThrow();
    }

    private static String mob(String type) {
        return "{'type':'" + type + "','weight':5,'minCount':1,'maxCount':2}";
    }

    @Test
    void aDeclaredCategoryIsFoundByTheNameTheModGaveIt() {
        String before = MobCategory.AXOLOTLS.getSerializedName();
        try {
            EnumBind.set(MobCategory.AXOLOTLS, "name", "cave_creature");
            assertSame(MobCategory.AXOLOTLS, MobCategoryNames1201.byName("cave_creature"));
            assertNull(MobCategoryNames1201.byName(before));
            MapLike<JsonElement> input = map("{'spawners':{'monster':[],'cave_creature':[" + mob("minecraft:bat") + "]}}");
            assertSame(input, MobCategoryNames1201.named(JsonOps.INSTANCE, input, "spawners", MobCategoryNames1201::byName, t -> null), "nothing to move");
        } finally {
            EnumBind.set(MobCategory.AXOLOTLS, "name", before);
        }
        assertSame(MobCategory.AXOLOTLS, MobCategoryNames1201.byName(before));
    }

    @Test
    void aListOfAStandInJoinsThatCategorysList() {
        MapLike<JsonElement> out = MobCategoryNames1201.named(JsonOps.INSTANCE, map("{'spawners':{'m:cave':[" + mob("m:b") + "],'creature':[" + mob("m:a") + "]}}"), "spawners",
                Map.of("m:cave", MobCategory.CREATURE, "creature", MobCategory.CREATURE)::get, t -> null);
        assertEquals(json("{'creature':[" + mob("m:a") + "," + mob("m:b") + "]}"), out.get("spawners"));
    }

    @Test
    void anEmptyOverrideOfAStandInSaysNothingAboutTheGamesCategory() {
        MapLike<JsonElement> out = MobCategoryNames1201.named(JsonOps.INSTANCE, map("{'spawn_overrides':{'m:cave':{'bounding_box':'full','spawns':[]},'ambient':{'bounding_box':'piece','spawns':[]}}}"),
                "spawn_overrides", Map.of("m:cave", MobCategory.MONSTER, "ambient", MobCategory.AMBIENT)::get, t -> null);
        assertEquals(json("{'ambient':{'bounding_box':'piece','spawns':[]}}"), out.get("spawn_overrides"));
    }

    @Test
    void anUndeclaredCategoryIsTheSameStandInForTheMobAndForTheList() {
        assertSame(MobCategory.CREATURE, RoundCompat.createMobCategory("computed_test_name", "testmod:computed", 10, true, true, 128));
        assertSame(MobCategory.CREATURE, MobCategoryNames1201.byName("testmod:computed"));
        assertSame(MobCategory.MONSTER, RoundCompat.createMobCategory("computed_test_name2", "testmod:computed2", 10, false, true, 128));
        assertSame(MobCategory.MONSTER, MobCategoryNames1201.byName("testmod:computed2"));
    }

    @Test
    void aBiomeWithAnUnknownCategoryLoadsAndEachMobIsListedWhereItIsCounted() {
        MobSpawnSettings read = MobCategoryNames1201.reading(MobSpawnSettings.CODEC, "spawners").codec().parse(JsonOps.INSTANCE,
                json("{'spawners':{'monster':[" + mob("minecraft:zombie") + "],'gone:sky':[" + mob("minecraft:cow") + "," + mob("minecraft:skeleton") + "]},'spawn_costs':{}}")).getOrThrow();
        assertEquals(List.of(EntityType.ZOMBIE, EntityType.SKELETON), read.getMobs(MobCategory.MONSTER).unwrap().stream().map(s -> s.type).toList());
        assertEquals(List.of(EntityType.COW), read.getMobs(MobCategory.CREATURE).unwrap().stream().map(s -> s.type).toList());
    }

    @Test
    void aStructuresOverrideKeepsItsBox() {
        MapLike<JsonElement> out = MobCategoryNames1201.named(JsonOps.INSTANCE, map("{'spawn_overrides':{'gone:sky':{'bounding_box':'full','spawns':[" + mob("m:a") + "]},'gone:none':{'bounding_box':'full','spawns':[]}}}"),
                "spawn_overrides", k -> null, t -> MobCategory.AMBIENT);
        assertEquals(json("{'ambient':{'bounding_box':'full','spawns':[" + mob("m:a") + "]}}"), out.get("spawn_overrides"));
    }
}
