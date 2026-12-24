package org.kylepitcock.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyLang;

/**
 * Two 1.12 regressions found by a native inspection mod: a modern description id whose text the mod's lang has under another key (a block's
 * plain key whose ItemBlock adds the mod's namespace, an entity type's modern key) resolves to that text; and a 1.12 stairs block takes the
 * model block's hardness and blast resistance, as 1.12's BlockStairs constructor did.
 */
class DescriptionKeys1122Test {
    /** A language holding only the given keys. */
    private static Language language(Map<String, String> keys) {
        return new Language() {
            @Override public String getOrDefault(String key, String fallback) { return keys.getOrDefault(key, fallback); }
            @Override public boolean has(String key) { return keys.containsKey(key); }
            @Override public boolean isDefaultRightToLeft() { return false; }
            @Override public FormattedCharSequence getVisualOrder(FormattedText text) { return FormattedCharSequence.EMPTY; }
        };
    }

    @Test
    void aliasedKeyShowsFirstCandidateTheLanguageHas() {
        Language lang = language(Map.of("tile.aliasfixture:wood0Stairs.name", "Fixture Stairs", "entity.aliasfixture:burst.name", "Burst"));
        assertNull(LegacyLang.lookup(lang, "tile.wood0Stairs.aliasfixture.name"), "an unknown key stays unknown");
        LegacyLang.alias("tile.wood0Stairs.aliasfixture.name", () -> List.of("tile.aliasfixture:wood0Stairs.name"));
        assertEquals("Fixture Stairs", LegacyLang.lookup(lang, "tile.wood0Stairs.aliasfixture.name"));
        // an entity type's modern key: the legacy keys in order, the first one the language holds wins
        LegacyLang.alias("entity.aliasfixture.burst", () -> List.of("entity.aliasfixture.aliasfixture:burst.name", "entity.aliasfixture:burst.name"));
        assertEquals("Burst", LegacyLang.lookup(lang, "entity.aliasfixture.burst"));
        // no candidate with text: still a miss (the caller shows the key)
        LegacyLang.alias("entity.aliasfixture.none", () -> List.of("entity.aliasfixture:none.name"));
        assertNull(LegacyLang.lookup(lang, "entity.aliasfixture.none"));
    }

    @Test
    void unnamedKeyShowsItsFallbackTextLast() {
        Language lang = language(Map.of("tile.fbfixture:fakeAir.name", "Named"));
        LegacyLang.fallbackText("tile.fbfixtureOther.name", LegacyLang.readable("tile.fbfixtureOther"));
        assertEquals("Fbfixture Other", LegacyLang.lookup(lang, "tile.fbfixtureOther.name"));
        // an alias with text wins over the fallback
        LegacyLang.alias("tile.fakeAirFb.name", () -> List.of("tile.fbfixture:fakeAir.name"));
        LegacyLang.fallbackText("tile.fakeAirFb.name", "Fake Air");
        assertEquals("Named", LegacyLang.lookup(lang, "tile.fakeAirFb.name"));
        assertEquals("Fake Air", LegacyLang.readable("fakeAir"));
        assertEquals("Gaia Head Block", LegacyLang.readable("tile.mymod:gaiaHeadBlock"));
        assertEquals("Solid Vine", LegacyLang.readable("solid_vine"));
    }

    @Test
    void aliasThatPointsBackAtItselfDoesNotLoop() {
        Language lang = language(Map.of());
        LegacyLang.alias("tile.loopfixture_a.name", () -> List.of("tile.loopfixture_b.name"));
        LegacyLang.alias("tile.loopfixture_b.name", () -> {
            // a candidate list built by looking the key up again (a block whose item asks the block)
            LegacyLang.lookup(lang, "tile.loopfixture_a.name");
            return List.of("tile.loopfixture_a.name");
        });
        assertNull(LegacyLang.lookup(lang, "tile.loopfixture_a.name"));
    }

    private static Object previousDist;
    private static Object previousLoadingModList;

    /** The game's bootstrap, as the other 1.12 block tests run it (FML's dist and an empty mod list must exist first). */
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        previousDist = dist.get(null);
        var instance = net.neoforged.fml.loading.LoadingModList.class.getDeclaredField("INSTANCE");
        instance.setAccessible(true);
        previousLoadingModList = instance.get(null);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @org.junit.jupiter.api.AfterAll
    static void restoreLoaderState() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, previousDist);
        var instance = net.neoforged.fml.loading.LoadingModList.class.getDeclaredField("INSTANCE");
        instance.setAccessible(true);
        instance.set(null, previousLoadingModList);
    }

    @Test
    void stairsTakeTheModelBlocksHardnessAndResistance() {
        var model = new legacyconnector.v1_12_2.net.minecraft.block.Block(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK);
        model.setHardness(2.0F).setResistance(10.0F);
        var stairs = new legacyconnector.v1_12_2.net.minecraft.block.BlockStairs(model.getDefaultState()) {};
        assertEquals(2.0F, stairs.mcc$hardness(), 1e-6F, "hardness of the model block");
        assertEquals(model.mcc$resistance(), stairs.mcc$resistance(), 1e-6F, "1.12 stored a third of the model's resistance and tripled it back");
        // a mod's own setHardness after the constructor still wins
        stairs.setHardness(0.5F);
        assertEquals(0.5F, stairs.mcc$hardness(), 1e-6F);
    }
}
