package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Pairs of legacy methods where the original game calls the second from the first. A mod may replace or override the first with code that ends in
 * the second, so the second must never lead back to the first: that would be an endless loop.
 */
class CallDirectionTest {
    @ParameterizedTest(name = "{0}: {4} does not call {2}")
    @CsvSource({
        "v1_7_10, net/minecraft/entity/player/EntityPlayer, openGui, cpw/mods/fml/common/network/internal/FMLNetworkHandler, openGui, true",
        "v1_12_2, net/minecraft/entity/player/EntityPlayer, openGui, net/minecraftforge/fml/common/network/internal/FMLNetworkHandler, openGui, true",
        "v1_7_10, net/minecraft/client/gui/GuiScreen, drawWorldBackground, net/minecraft/client/gui/GuiScreen, drawBackground, true",
        "v1_12_2, net/minecraft/client/gui/GuiScreen, drawWorldBackground, net/minecraft/client/gui/GuiScreen, drawBackground, true",
        "v1_7_10, net/minecraft/client/multiplayer/PlayerControllerMP, clickBlock, net/minecraft/client/multiplayer/PlayerControllerMP, clickBlockCreative, false",
        "v1_7_10, net/minecraft/world/World, setBlock, net/minecraft/world/chunk/Chunk, setBlockIDWithMetadata, false",
        "v1_7_10, net/minecraft/world/World, setBlock, net/minecraft/world/chunk/Chunk, func_150807_a, false",
        "v1_7_10, net/minecraft/world/World, setBlockMetadataWithNotify, net/minecraft/world/chunk/Chunk, setBlockMetadata, false",
        "v1_12_2, net/minecraft/client/gui/FontRenderer, renderString, net/minecraft/client/gui/FontRenderer, renderStringAtPos, true",
    })
    void theInnerMethodNeverLeadsBack(String version, String outerClass, String outer, String innerClass, String inner, boolean outerCallsInner) throws Exception {
        String root = "legacyconnector/" + version + "/";
        Set<String> fromInner = calls(root + innerClass, inner);
        assertFalse(fromInner.isEmpty(), "no such method, or it does nothing: " + innerClass + "." + inner);
        assertFalse(fromInner.contains(root + outerClass + "." + outer), innerClass + "." + inner + " leads back to " + outerClass + "." + outer);
        if (outerCallsInner) {
            assertTrue(calls(root + outerClass, outer).contains(root + innerClass + "." + inner), outerClass + "." + outer + " goes through " + inner + ", as in the original");
        }
    }

    private static Set<String> calls(String owner, String method) throws Exception {
        Set<String> out = new HashSet<>();
        try (var in = CallDirectionTest.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    if (!name.equals(method) || (access & Opcodes.ACC_BRIDGE) != 0) return null;
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitMethodInsn(int opcode, String callOwner, String callName, String callDesc, boolean itf) {
                            out.add(callOwner + "." + callName);
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return out;
    }
}
