package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A coremod patch that finds a vanilla call by its old descriptor ({@code GameRenderer.render(FJZ)V}, a 1.16.5 world map's per-frame hook in
 * {@code Minecraft.runTick}) looks for the 1.21.1 one; a target's own methodDesc and other calls with the same descriptor are left.
 */
class JsCoremodCallDescriptor1201Test {
    private static final String NEW = "(Lnet/minecraft/client/DeltaTracker;Z)V";

    @Test
    void aCallFoundByOwnerNameAndOldDescriptorFindsTheNewOne() {
        String line = "insertOnInvoke(methodNode, insnToInsert, true, 'net/minecraft/client/renderer/GameRenderer', 'render', 'func_195458_a', '(FJZ)V')";
        String out = JsCoremods1201.callDescriptors("var x = 1\n" + line + "\n");
        assertTrue(out.contains("'render', 'func_195458_a', '" + NEW + "')"), out);
        assertTrue(out.startsWith("var x = 1\n") && out.endsWith(")\n"), out);
    }

    @Test
    void theWholeConversionRenamesTheSrgNameAndTheDescriptor() {
        String script = "function initializeCoreMod() { return {\n"
                + "  'x': {'target': {'type': 'METHOD', 'class': 'net.minecraft.client.Minecraft', 'methodName': 'func_195542_b', 'methodDesc': '(Z)V'},\n"
                + "  'transformer': function(m) {\n"
                + "    insertOnInvoke(m, l, true, 'net/minecraft/client/renderer/GameRenderer', 'render', 'func_195458_a', '(FJZ)V')\n"
                + "    return m }}}}\n";
        String out = JsCoremods1201.convert(script, c -> null, Map.of("func_195542_b", "runTick", "func_195458_a", "render"));
        assertTrue(out.contains("'GameRenderer', 'render', 'render', '" + NEW + "')") || out.contains("GameRenderer', 'render', 'render', '" + NEW + "')"), out);
        assertTrue(out.contains("'methodName': 'runTick', 'methodDesc': '(Z)V'"), out);
    }

    @Test
    void targetsAndOtherCallsAreLeft() {
        String target = "'target': {'type': 'METHOD', 'class': 'net.minecraft.client.renderer.GameRenderer', 'methodName': 'render', 'methodDesc': '(FJZ)V'}";
        assertEquals(target, JsCoremods1201.callDescriptors(target));
        String other = "insertOnInvoke(m, l, true, 'net/minecraft/client/renderer/LevelRenderer', 'renderLevel', 'renderLevel', '(FJZ)V')";
        assertEquals(other, JsCoremods1201.callDescriptors(other));
    }
}
