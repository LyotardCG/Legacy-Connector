package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Add-on data in the 1.20.1 form of a mod whose native build is installed (files shaped like those of Iron's Spells add-ons). */
class ModData1201Test {
    private Predicate<String> before;

    @BeforeEach
    void installed() {
        before = DataConverter1201.nativeBuild;
        DataConverter1201.nativeBuild = id -> id.equals("citadel") || id.equals("irons_spellbooks") || id.equals("patchouli") || id.equals("farmersdelight");
    }

    @AfterEach
    void reset() {
        DataConverter1201.nativeBuild = before;
    }

    private static JsonObject one(String path, String json) {
        List<DataConverter1201.Out> outs = DataConverter1201.convert(path, json.getBytes(StandardCharsets.UTF_8), new DataConverter1201.Stats());
        assertEquals(1, outs.size());
        return JsonParser.parseString(new String(outs.get(0).data(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void same(String expected, JsonElement actual) {
        assertEquals(JsonParser.parseString(expected), actual);
    }

    private static final String BREW = """
            {"type":"irons_spellbooks:alchemist_cauldron_brew","base_fluid":{"Amount":500,"Tag":{"irons_spellbooks:bottle_type":"REGULAR",
             "Potion":"irons_spellbooks:instant_mana_one"},"FluidName":"irons_spellbooks:potion"},"input":{"item":"a:beetroot"},
             "results":[{"Amount":250,"FluidName":"a:tequila"}]}""";

    /** The icons of Alex's Caves' advancements (its jar's own files): Citadel 2.7 reads the picture, the effect and the shown item from components of its own. */
    @Test
    void anAdvancementsCitadelIconCarriesWhatItShows() {
        same("{\"id\":\"citadel:icon_item\",\"components\":{\"citadel:icon_location\":\"a:textures/icon/stomp.png\"}}",
                icon("citadel:icon_item", "{IconLocation:\\\"a:textures/icon/stomp.png\\\"}"));
        same("{\"id\":\"citadel:effect_item\",\"components\":{\"citadel:display_effect\":\"a:deepsight\"}}",
                icon("citadel:effect_item", "{DisplayEffect:\\\"a:deepsight\\\"}"));
        same("""
                {"id":"citadel:fancy_item","components":{"citadel:custom_render_display":
                 {"item":"minecraft:warped_fungus","bob":false,"zoom":false,"scale":1,"spin":false,"shake":true}}}""",
                icon("citadel:fancy_item", "{DisplayItem:\\\"minecraft:warped_fungus\\\", DisplayBob:0, DisplayZoom:0, DisplayScale:1, DisplaySpin:0, DisplayShake:1}"));
    }

    @Test
    void theSameKeysOfAnotherModsItemOrWithoutAShownItemStayItsOwn() {
        same("{\"id\":\"a:stand\",\"components\":{\"minecraft:custom_data\":\"{DisplayItem:\\\"a:b\\\"}\"}}", icon("a:stand", "{DisplayItem:\\\"a:b\\\"}"));
        // a component without its item could not be read, and the whole advancement would be lost with it
        same("{\"id\":\"citadel:fancy_item\",\"components\":{\"minecraft:custom_data\":\"{DisplayShake:1}\"}}", icon("citadel:fancy_item", "{DisplayShake:1}"));
    }

    private static JsonElement icon(String item, String nbt) {
        return one("data/a/advancements/i.json", "{\"display\":{\"icon\":{\"item\":\"" + item + "\",\"nbt\":\"" + nbt + "\"},\"title\":\"t\"},\"criteria\":{}}")
                .getAsJsonObject("display").get("icon");
    }

    @Test
    void aFluidStackOfARecipeIsWrittenAsTheGamesCodecReadsIt() {
        JsonObject r = one("data/a/recipes/brew.json", BREW);
        same("""
                {"id":"irons_spellbooks:potion","amount":500,"components":{"irons_spellbooks:potion_bottle_type":"regular",
                 "minecraft:potion_contents":{"potion":"irons_spellbooks:instant_mana_one"}}}""", r.get("base_fluid"));
        same("[{\"id\":\"a:tequila\",\"amount\":250}]", r.get("results"));
        // the hosted serializer of a translated mod is handed the form it was written for
        same("[{\"Amount\":250,\"FluidName\":\"a:tequila\"}]", r.getAsJsonObject(DataConverter1201.ORIGINAL_KEY).get("results"));
    }

    @Test
    void aCuttingRecipesResultsAreStacksWithAChance() {
        JsonObject r = one("data/a/recipes/cut.json", """
                {"type":"farmersdelight:cutting","ingredients":[{"item":"a:cake"}],"sound":"minecraft:item.axe.strip",
                 "tool":{"type":"farmersdelight:tool_action","action":"axe_strip"},
                 "result":[{"item":"a:slice","count":7},{"item":"a:crumb","chance":0.1}]}""");
        same("[{\"item\":{\"id\":\"a:slice\",\"count\":7}},{\"chance\":0.1,\"item\":{\"id\":\"a:crumb\"}}]", r.get("result"));
        same("{\"type\":\"farmersdelight:item_ability\",\"action\":\"axe_strip\"}", r.get("tool"));
        same("{\"sound_id\":\"minecraft:item.axe.strip\"}", r.get("sound"));
    }

    @Test
    void aResultStackNamesItsIdBesideTheItem() {
        JsonObject r = one("data/a/recipes/empty.json", """
                {"type":"irons_spellbooks:alchemist_cauldron_empty","fluid":{"Amount":250,"FluidName":"a:wine"},"input":{"item":"minecraft:glass_bottle"},
                 "result":{"count":1,"item":"a:wine"}}""");
        same("{\"count\":1,\"item\":\"a:wine\",\"id\":\"a:wine\"}", r.get("result"));
        same("{\"item\":\"minecraft:glass_bottle\"}", r.get("input"));
    }

    @Test
    void theSpellsOfAStackBecomeItsComponent() {
        JsonObject r = one("data/a/recipes/scroll.json", """
                {"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:paper"}],"result":{"item":"irons_spellbooks:scroll",
                 "nbt":"{ISB_Spells:{maxSpells:1,mustEquip:0b,spellWheel:0b,Improved:1b,data:[{id:\\"a:force\\",index:0,level:2,locked:1b}]},other:1b}"}}""");
        same("""
                {"irons_spellbooks:spell_container":{"maxSpells":1,"mustEquip":false,"spellWheel":false,"improved":true,
                  "data":[{"id":"a:force","index":0,"level":2,"locked":true}]},"minecraft:custom_data":"{other:1b}"}""",
                r.getAsJsonObject("result").get("components"));
    }

    @Test
    void withoutTheNativeBuildTheStackKeepsItsTag() {
        DataConverter1201.nativeBuild = id -> false;
        JsonObject r = one("data/a/recipes/scroll.json", """
                {"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:paper"}],"result":{"item":"irons_spellbooks:scroll",
                 "nbt":"{ISB_Spells:{maxSpells:1}}"}}""");
        same("{\"minecraft:custom_data\":\"{ISB_Spells:{maxSpells:1}}\"}", r.getAsJsonObject("result").get("components"));
        JsonObject orb = one("data/a/irons_spellbooks/upgrade_orb_type/hydro.json", ORB);
        assertEquals("MULTIPLY_BASE", orb.get("operation").getAsString());
    }

    private static final String ORB = """
            {"attribute":"a:hydro_spell_power","amount":0.05,"operation":"MULTIPLY_BASE",
             "containerItem":{"Count":1,"id":"a:orb","tag":{"irons_spellbooks:upgrade_orb_type":"a:hydro"}}}""";

    @Test
    void anUpgradeOrbTypeUsesTheNewOperationAndStack() {
        same("""
                {"attribute":"a:hydro_spell_power","amount":0.05,"operation":"add_multiplied_base",
                 "containerItem":{"count":1,"id":"a:orb","components":{"irons_spellbooks:upgrade_orb_type":"a:hydro"}}}""",
                one("data/a/irons_spellbooks/upgrade_orb_type/hydro.json", ORB));
    }

    @Test
    void aLootFunctionsSpellFilterIsAnObject() {
        JsonObject t = one("data/a/loot_tables/chests/x.json", """
                {"type":"minecraft:chest","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"irons_spellbooks:scroll","functions":[
                 {"function":"irons_spellbooks:randomize_spell","school":"irons_spellbooks:lightning","quality":{"min":0.1,"max":0.65}},
                 {"function":"irons_spellbooks:randomize_spell","spell_filter":{"spells":["a:b"],"force":true}}]}]}]}""");
        JsonElement functions = t.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().get("functions");
        same("""
                [{"function":"irons_spellbooks:randomize_spell","quality":{"min":0.1,"max":0.65},"spell_filter":{"school":"irons_spellbooks:lightning"}},
                 {"function":"irons_spellbooks:randomize_spell","spell_filter":{"spells":["a:b"],"force":true}}]""", functions);
    }

    @Test
    void aGuideBooksStackWithSpellsIsWrittenWithComponents() {
        JsonObject page = one("assets/a/patchouli_books/b/en_us/entries/x.json", """
                {"pages":[{"item":"irons_spellbooks:scroll{ISB_Spells:{maxSpells:1,mustEquip:0b,data:[]}}","text":"see {this}, a:b"}]}""")
                .getAsJsonArray("pages").get(0).getAsJsonObject();
        assertEquals("irons_spellbooks:scroll[irons_spellbooks:spell_container={\"maxSpells\":1,\"mustEquip\":false,\"data\":[]}]", page.get("item").getAsString());
        assertEquals("see {this}, a:b", page.get("text").getAsString());
        assertFalse(page.has("components"));
    }
}
