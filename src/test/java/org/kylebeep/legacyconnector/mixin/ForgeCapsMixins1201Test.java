package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.Caps1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forge 1.20.1's {@code getCapability(cap)} is {@code getCapability(cap, null)} ({@code ICapabilityProvider}'s default), so a block entity that overrides the
 * sided form is asked by both. A body of its own in a mixin of the game's class hid the override: a machine reading its energy or items in {@code load}
 * got no handler while the chunk was loaded (no level yet) and came back empty.
 */
class ForgeCapsMixins1201Test {
    @Test
    void theGameObjectsLeaveTheUnsidedFormToTheInterface() throws Exception {
        String sided = "(Llegacyconnector/v1_20_1/net/minecraftforge/common/capabilities/Capability;Lnet/minecraft/core/Direction;)"
                + "Llegacyconnector/v1_20_1/net/minecraftforge/common/util/LazyOptional;";
        for (String mixin : new String[] {"BlockEntityForgeCapsMixin", "EntityForgeCapsMixin", "ItemStackForgeCapsMixin", "LevelChunkForgeCapsMixin"}) {
            ClassNode node = new ClassNode();
            // read as a file: a mixin class cannot be loaded
            try (InputStream in = getClass().getClassLoader().getResourceAsStream("org/kylebeep/legacyconnector/mixin/" + mixin + ".class")) {
                assertNotNull(in, mixin);
                new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
            }
            List<String> found = new ArrayList<>();
            for (MethodNode m : node.methods) if (m.name.equals("getCapability") && (m.access & Opcodes.ACC_SYNTHETIC) == 0) found.add(m.desc);
            assertEquals(List.of(sided), found, mixin);
        }
    }

    /** As the mixin makes the game's class. */
    private static class GameObject implements ICapabilityProvider {
        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return LazyOptional.empty();
        }
    }

    @Test
    void anOverrideOfTheSidedFormAnswersBoth() {
        LazyOptional<Object> own = LazyOptional.of(Object::new);
        GameObject machine = new GameObject() {
            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
                return own.cast();
            }
        };
        assertSame(own, Caps1201.getCapability(machine, null));
        assertSame(own, Caps1201.getCapability(machine, null, Direction.UP));
    }
}
