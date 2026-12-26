package org.kylebeep.legacyconnector.compat.kubejs;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

/** Golden test: which Forge literals of a 1.20.1 KubeJS script are translated, and which stay. */
class LegacyScriptTagsTest {
    /** The converter's rule for the test: forge:x -> c:x, with one renamed path as the pairs table has. */
    private static final UnaryOperator<String> MAP = id -> id.equals("forge:cobblestone") ? "c:cobblestones" : "c:" + id.substring(6);

    @Test
    void wholeTagLiteralsAreTranslatedAndForgeIdsStay() {
        String[] lines = {
                "                    } else if (result.item.hasOwnProperty('tag')) {",
                "                        if (result.item.tag == \"forge:pollen\") {",
                "    event.custom({ type: 'forge:nbt', item: 'minecraft:stick' }) // forge:pollen in a comment",
                "    event.add('#forge:cobblestone', 'minecraft:stone')",
                "    Ingredient.of(\"#forge:ingots/\" + metal)",
                "    let x = `forge:pollen` /* \"forge:pollen\"",
                "       still a comment 'forge:pollen' */ let y = 'forge:mod_loaded'",
                "    let path = 'kubejs:forge:odd'",
        };
        String[] expected = {
                lines[0],
                "                        if (result.item.tag == \"c:pollen\") {",
                lines[2],
                "    event.add('#c:cobblestones', 'minecraft:stone')",
                lines[4],
                // a template literal without an expression is a plain string
                "    let x = `c:pollen` /* \"forge:pollen\"",
                lines[6],
                lines[7],
        };
        assertEquals(3, LegacyScriptTags.translate("server_scripts:test.js", lines, MAP));
        assertArrayEquals(expected, lines);
    }

    /**
     * ATM9's client script load_model_fix.js writes generated models: {@code parent: "forge:item/default"} is a model id (the layer answers it under
     * its Forge name), not a tag; rewritten to c:item/default, 1131 items had no model. A literal is judged by the key it is the value of.
     */
    @Test
    void aResourceIdByItsKeyIsNotATag() {
        String[] lines = {
                "    allthemods.add(rl, { parent: \"forge:item/default\" })",
                "    allthemods.add(rl, { \"parent\": 'forge:block/default', loader: \"forge:fluid_container\" })",
                "    event.add('forge:add_features', { type: 'forge:add_features', layer0: 'forge:item/x' })",
                "            tag: 'forge:crude_oil', fluidTag: 'forge:creosote'",
        };
        String[] expected = {
                lines[0],
                lines[1],
                lines[2],
                "            tag: 'c:crude_oil', fluidTag: 'c:creosote'",
        };
        assertEquals(2, LegacyScriptTags.translate("client_scripts:load_model_fix.js", lines, MAP));
        assertArrayEquals(expected, lines);
    }

    @Test
    void escapedQuotesAndMultiLineTemplatesAreSkipped() {
        String[] lines = {
                "    let s = 'it\\'s forge:pollen', t = `start",
                "forge:pollen`, u = \"forge:pollen\"",
        };
        assertEquals(1, LegacyScriptTags.translate("x.js", lines, MAP));
        assertEquals("forge:pollen`, u = \"c:pollen\"", lines[1]);
        assertEquals("    let s = 'it\\'s forge:pollen', t = `start", lines[0]);
    }

    /** KubeJS's counted ingredient string keeps its count; the tag after it is translated like a whole tag literal. */
    @org.junit.jupiter.api.Test
    void countedIngredientKeepsItsCount() {
        String[] lines = {"event.shaped('a', ['A'], {A: '4x #forge:pollen'}) // '2x forge:pollen' stays: no #", "let n = '2x forge:pollen'"};
        assertEquals(1, LegacyScriptTags.translate("x.js", lines, MAP));
        assertEquals("event.shaped('a', ['A'], {A: '4x #c:pollen'}) // '2x forge:pollen' stays: no #", lines[0]);
        assertEquals("let n = '2x forge:pollen'", lines[1]);
    }

    /**
     * ATM9's ore processing and unification scripts build tags in template literals ({@code `#forge:ores/${material}`}, 71 of them): the fixed
     * category is mapped; paths the table renames as a whole under it are asked at run time, so a value naming one gets its own name.
     */
    @Test
    void aTemplateLiteralTagGetsItsCategoryMapped() {
        java.util.function.Function<String, java.util.Map<String, String>> renamed = prefix -> prefix.equals("ingots/")
                ? java.util.Map.of("ingots/brick", "bricks/normal", "ingots/nether_brick", "bricks/nether") : java.util.Map.of();
        String[] lines = {
                "    let oreTag = Ingredient.of(`#forge:ores/${material}`)",
                "    ingredients: [{tag: `forge:storage_blocks/raw_${atm_ore}`}],",
                "    let ingotTag = Ingredient.of(`#forge:ingots/${material}`)",
                "    let a = `#forge:${kind}/iron`, b = `#forge:ores/${m}${n}_x`, c = `${n}x #forge:ores/${m}`, d = `forge:ores/${m.replace('}', '')}`",
                "    console.log(`${material} does not have forge:dusts/${material}`)",
        };
        assertEquals(4, LegacyScriptTags.translate("x.js", lines, MAP, renamed));
        assertEquals("    let oreTag = Ingredient.of(`#c:ores/${material}`)", lines[0]);
        assertEquals("    ingredients: [{tag: `c:storage_blocks/raw_${atm_ore}`}],", lines[1]);
        assertEquals("    let ingotTag = Ingredient.of(`#c:${(function(r){var t={\"brick\":\"bricks/normal\",\"nether_brick\":\"bricks/nether\"};"
                + "return Object.prototype.hasOwnProperty.call(t,r)?t[r]:\"ingots/\"+r;})(\"\"+(material))}`)", lines[2]);
        // the category is not fixed, a count prefix in a template, an expression with a brace, a sentence: left alone (b is one tag: mapped)
        assertEquals("    let a = `#forge:${kind}/iron`, b = `#c:ores/${m}${n}_x`, c = `${n}x #forge:ores/${m}`, d = `forge:ores/${m.replace('}', '')}`", lines[3]);
        assertEquals("    console.log(`${material} does not have forge:dusts/${material}`)", lines[4]);
    }

    /** KubeJS 1802 evaluates one source string: it is translated line by line, its line breaks (\r\n too) kept; an untouched script is the same string. */
    @Test
    void aWholeSourceIsTranslatedKeepingItsLineBreaks() {
        String source = "// priority: 1\r\nlet a = \"#forge:pollen\";\r\nlet b = 'x';\n";
        String out = LegacyScriptTags.translateSource(source, lines -> LegacyScriptTags.translate("x.js", lines, MAP));
        assertEquals("// priority: 1\r\nlet a = \"#c:pollen\";\r\nlet b = 'x';\n", out);
        String plain = "let b = 'x';\n";
        org.junit.jupiter.api.Assertions.assertSame(plain, LegacyScriptTags.translateSource(plain, lines -> LegacyScriptTags.translate("x.js", lines, MAP)));
    }

    public static final class WithLines {
        public String[] lines = {"a"};
    }

    public static final class WithoutLines {
        public String location = "x";
    }

    /** 1902/2001 keep the lines on ScriptFileInfo (translated at preload); 1802 has none (translated as it is evaluated). */
    @Test
    void onlyAScriptInfoWithLinesIsTranslatedAtPreload() {
        org.junit.jupiter.api.Assertions.assertTrue(LegacyScriptTags.keepsLines(WithLines.class));
        org.junit.jupiter.api.Assertions.assertFalse(LegacyScriptTags.keepsLines(WithoutLines.class));
        assertArrayEquals(new String[] {"a"}, LegacyScriptTags.linesOf(new WithLines()));
        assertEquals(null, LegacyScriptTags.linesOf(new WithoutLines()));
    }
}
