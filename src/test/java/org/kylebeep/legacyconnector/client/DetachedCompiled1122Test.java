package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.CompiledChunk;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.RenderChunk;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A render chunk a mod made itself answers with what was compiled at its place, once the renderer took it for compiling. */
class DetachedCompiled1122Test {
    @BeforeAll
    static void game() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static void set(Object o, String name, Object value) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(o, value);
    }

    private static DetachedSection compiledSection(RenderChunk chunk) throws Exception {
        var make = DetachedSection.class.getDeclaredConstructor(Object.class, int.class, int.class, int.class);
        make.setAccessible(true);
        DetachedSection section = make.newInstance(chunk, 16, 144, -16);
        VisibilitySet faces = new VisibilitySet();
        faces.add(Set.of(Direction.NORTH, Direction.SOUTH));
        set(section, "compiled", new DetachedSection.Compiled(List.of(), faces));
        return section;
    }

    @Test
    void facesOfTheCompiledSectionReachTheMod() throws Exception {
        RenderChunk chunk = new RenderChunk(null, null, 0);
        chunk.setPosition(16, 144, -16);
        set(chunk, "mcc$own", compiledSection(chunk));
        assertSame(CompiledChunk.DUMMY, chunk.getCompiledChunk(), "not queued yet");
        chunk.mcc$takenForCompile();
        CompiledChunk compiled = chunk.getCompiledChunk();
        assertTrue(compiled.isVisible(EnumFacing.NORTH, EnumFacing.SOUTH));
        assertFalse(compiled.isVisible(EnumFacing.NORTH, EnumFacing.EAST));
        assertSame(compiled, chunk.getCompiledChunk(), "one object per compile");
    }

    @Test
    void anUncompiledOrMovedChunkIsNotCompiled() throws Exception {
        RenderChunk chunk = new RenderChunk(null, null, 0);
        chunk.setPosition(16, 144, -16);
        chunk.mcc$takenForCompile();
        assertSame(CompiledChunk.DUMMY, chunk.getCompiledChunk(), "nothing compiled at its place");
        set(chunk, "mcc$own", compiledSection(chunk));
        assertTrue(chunk.getCompiledChunk() != CompiledChunk.DUMMY);
        chunk.setPosition(32, 144, -16);
        assertSame(CompiledChunk.DUMMY, chunk.getCompiledChunk(), "another place");
    }

    @Test
    void whatTheModCompiledItselfWins() throws Exception {
        RenderChunk chunk = new RenderChunk(null, null, 0);
        CompiledChunk mods = new CompiledChunk();
        chunk.setCompiledChunk(mods);
        chunk.mcc$takenForCompile();
        assertSame(mods, chunk.getCompiledChunk());
    }
}
