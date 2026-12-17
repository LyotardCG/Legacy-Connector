package org.kylepitcock.legacyconnector.compat.rple;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LightRulesTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private final Map<String, List<List<LightRules.Target>>> blocks = new HashMap<>();

    private void block(String id, IntFunction<List<LightRules.Target>> states) {
        List<List<LightRules.Target>> out = new ArrayList<>();
        for (int meta = 0; meta < 16; meta++) out.add(states.apply(meta));
        blocks.put(id, out);
    }

    private static LightRules.Target hosted(String block, int meta) {
        return new LightRules.Target(block, true, Map.of("meta", "" + meta), Map.of("meta", "0"), Set.of());
    }

    private static List<LightRules.Target> vanilla(BlockState state) {
        return List.of(HostedBlocks.target(state));
    }

    private LightRules rules(String brightness) {
        return new LightRules(ColorConfig.parse("{\"brightness\": " + brightness + "}", false).brightness, blocks::get);
    }

    private void expect(String json, String brightness) {
        JsonObject out = new JsonObject();
        rules(brightness).write(out, Set.of(), LightRules::emitter);
        assertEquals(JsonParser.parseString(json), out);
    }

    @Test
    void hostedBlocksUseTheirMetadata() {
        block("Mod:lamp", meta -> List.of(hosted("mod:lamp", meta)));
        expect("{'mod:lamp': '#FF8800;F'}", "{'Mod:lamp': '0xF80'}");
        expect("{'mod:lamp': {'default': '#FF8800;F', 'states': {'meta=3': '#0000FF;F'}}}", "{'Mod:lamp': '0xF80', 'Mod:lamp:3': '0x00F'}");
        // no color for the rest: left to Colorful Lighting
        expect("{'mod:lamp': {'states': {'meta=3': '#0000FF;F', 'meta=4': '#000000;0'}}}", "{'Mod:lamp:3': '0x00F', 'Mod:lamp:4': '0x000'}");
        expect("{}", "{'Mod:lamp:16': '0x00F'}");
    }

    @Test
    void subtypesThatBecameBlocksOfTheirOwn() {
        block("Mod:lamp", meta -> List.of(hosted(meta == 2 || meta == 10 ? "mod:lamp_2" : "mod:lamp", meta)));
        expect("{'mod:lamp': '#FFFFFF;F', 'mod:lamp_2': '#FF0000;F'}", "{'Mod:lamp': '0xFFF', 'Mod:lamp:2': '0xF00', 'Mod:lamp:10': '0xF00'}");
        expect("{'mod:lamp_2': {'states': {'meta=2': '#FF0000;F'}}}", "{'Mod:lamp:2': '0xF00'}");
    }

    @Test
    void deepslateTwins() {
        block("Mod:ore", meta -> List.of(hosted("mod:ore", meta), hosted("mod:deepslate_ore", meta)));
        expect("{'mod:ore': '#00FF00;F', 'mod:deepslate_ore': '#00FF00;F'}", "{'Mod:ore': '0x0F0'}");
    }

    @Test
    void vanillaBlocksThatWereTwoIn1710() {
        BlockState furnace = Blocks.FURNACE.defaultBlockState();
        IntFunction<BlockState> facing = meta -> furnace.setValue(BlockStateProperties.HORIZONTAL_FACING,
                net.minecraft.core.Direction.from2DDataValue(meta & 3));
        block("minecraft:furnace", meta -> vanilla(facing.apply(meta)));
        block("minecraft:lit_furnace", meta -> vanilla(facing.apply(meta).setValue(BlockStateProperties.LIT, true)));
        expect("{'minecraft:furnace': {'states': {'lit=true': '#FFAA00;F'}}}", "{'minecraft:lit_furnace': '0xFA0'}");
        expect("{'minecraft:furnace': {'states': {'lit=false': '#000000;0', 'lit=true': '#FFAA00;F'}}}",
                "{'minecraft:furnace': '0x000', 'minecraft:lit_furnace': '0xFA0'}");
        // lit is the torch's default, and still named: the unlit torch is the same block
        block("minecraft:redstone_torch", meta -> vanilla(Blocks.REDSTONE_TORCH.defaultBlockState()));
        expect("{'minecraft:redstone_torch': {'states': {'lit=true': '#770000;F'}}}", "{'minecraft:redstone_torch': '0x700'}");
    }

    @Test
    void vanillasFlattening() {
        block("minecraft:stained_glass", meta -> vanilla((meta == 14 ? Blocks.RED_STAINED_GLASS : Blocks.WHITE_STAINED_GLASS).defaultBlockState()));
        expect("{'minecraft:red_stained_glass': '#FF0000;F'}", "{'minecraft:stained_glass:14': '0xF00'}");
    }

    @Test
    void blocksWithoutMetadataTakeOnlyTheWholeBlocksColor() {
        blocks.put("Mod:modern", List.of(vanilla(Blocks.GLOWSTONE.defaultBlockState())));
        expect("{'minecraft:glowstone': '#FFFFFF;F'}", "{'Mod:modern': '0xFFF', 'Mod:modern:3': '0xF00'}");
        expect("{}", "{'Mod:modern:3': '0xF00'}");
    }

    @Test
    void unknownBlocksAreCounted() {
        LightRules rules = rules("{'Gone:lamp': '0xFFF', 'Gone:lamp:1': '0xFF0', 'Gone:other': '0xFFF'}");
        assertEquals(Set.of("Gone:lamp", "Gone:other"), rules.missing);
        assertTrue(rules.blocks().isEmpty());
    }

    @Test
    void whoWins() {
        for (String name : List.of("pack", "own", "free", "both")) block("Mod:" + name, meta -> List.of(hosted("mod:" + name, meta)));
        String all = "{'Mod:pack': '0xF00', 'Mod:own': '0xF00', 'Mod:free': '0xF00', 'Mod:both': '0xF00'}";
        Set<String> packs = Set.of("mod:pack");
        Set<String> builtIn = Set.of("mod:own", "mod:both");
        assertEquals(JsonParser.parseString("{'mod:free': '#FF0000;F', 'mod:own': '#00FF00;F'}"),
                LightColors.merge(rules("{'Mod:own': '0x0F0', 'Mod:pack': '0x0F0'}"), rules(all), packs, builtIn, LightRules::emitter));
    }

    /** The ids go through the layer's own block tables. */
    @Test
    void vanillas1710Ids() {
        JsonObject out = new JsonObject();
        var colors = ColorConfig.parse("""
                {"brightness": {"minecraft:lit_furnace": "0xFA0", "minecraft:stained_glass:14": "0xF00", "minecraft:lit_pumpkin": "0xF80",
                 "minecraft:no_such_block": "0xFFF"}}""", false).brightness;
        LightRules rules = new LightRules(colors, new HostedBlocks());
        rules.write(out, Set.of(), LightRules::emitter);
        assertEquals(JsonParser.parseString("""
                {"minecraft:furnace": {"states": {"lit=true": "#FFAA00;F"}}, "minecraft:jack_o_lantern": "#FF8800;F",
                 "minecraft:red_stained_glass": "#FF0000;F"}"""), out);
        assertEquals(Set.of("minecraft:no_such_block"), rules.missing);
    }

    @Test
    void filters() {
        assertEquals("#FFFFFF;0", LightRules.filter(0xFFF));
        assertEquals("#FF0000;0", LightRules.filter(0xF00));
        assertEquals("#CC6633;3", LightRules.filter(0xC63)); // 15 becomes 12, 6, 3
        assertEquals("#000000;F", LightRules.filter(0)); // opaque
    }
}
