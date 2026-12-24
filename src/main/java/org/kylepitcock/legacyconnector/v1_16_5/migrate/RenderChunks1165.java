package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ClientRenderChunkInfo1201;

/**
 * 1.16's {@code WorldRenderer.renderChunks} and {@code chunksToCompile}, the two lists its level render worked from, and the sections mods made themselves.
 * <p>
 * 1.16 drew the sections of {@code renderChunks} (entries holding a section: 1.17+'s {@code RenderChunkInfo}) and compiled those of
 * {@code chunksToCompile}; {@code setupRender} filled both. A mod that renders another place (a camera feed) cancels {@code setupRender} for its render,
 * puts its own sections into {@code renderChunks} (and their dirty ones into {@code chunksToCompile}), renders the level into its own target and puts
 * the player's list back. 1.21.1 draws {@code visibleSections} and compiles its dirty ones in {@code compileSections}: {@link #renderChunks} is a
 * list of entries over {@code visibleSections} whose changes go back into it, so the level render draws and compiles what the mod put there, as 1.16
 * did. {@link #chunksToCompile} is the renderer's set of sections queued for compiling: the layer's mixin compiles the dirty ones after
 * {@code compileSections} ({@link #compileQueued}), as 1.16 compiled the set whether or not the section was drawn.
 * <p>
 * Sections a mod builds with 1.16's {@code new ChunkRender(dispatcher)} (then {@code setPosition}) are 1.21.1 sections outside the view area: index
 * -1, which the occlusion graph's section map answers with no node.
 */
public final class RenderChunks1165 {
    private static final Map<LevelRenderer, Set<SectionRenderDispatcher.RenderSection>> TO_COMPILE = Collections.synchronizedMap(new WeakHashMap<>());

    private RenderChunks1165() {
    }

    /** {@code levelRenderer.renderChunks}: the sections drawn this frame, as entries; changes to the list are changes to what is drawn. */
    public static ObjectList<ClientRenderChunkInfo1201> renderChunks(LevelRenderer renderer) {
        return new Live(ClientRenderChunkInfo1201.sections(renderer));
    }

    /** {@code levelRenderer.chunksToCompile}: the sections queued for compiling (compiled when dirty, after the level render's own compile step). */
    public static Set<SectionRenderDispatcher.RenderSection> chunksToCompile(LevelRenderer renderer) {
        return TO_COMPILE.computeIfAbsent(renderer, r -> Collections.synchronizedSet(new ObjectOpenHashSet<>()));
    }

    /** 1.16's {@code new ChunkRender(dispatcher)}: a section not in the view area (index -1) and not placed yet (origin -1, -1, -1, as 1.16's). */
    public static int noIndex() {
        return -1;
    }

    public static int unplaced() {
        return -1;
    }

    /**
     * Called by the layer's mixin at the end of 1.21.1's {@code compileSections}: the queued sections that are dirty and lit (1.21.1's own condition)
     * are compiled; the others stay queued for the next frame.
     */
    public static void compileQueued(LevelRenderer renderer, SectionRenderDispatcher dispatcher, ClientLevel level) {
        Set<SectionRenderDispatcher.RenderSection> queued = TO_COMPILE.get(renderer);
        if (queued == null || dispatcher == null || level == null) return;
        synchronized (queued) {
            if (queued.isEmpty()) return;
            RenderRegionCache cache = new RenderRegionCache();
            for (Iterator<SectionRenderDispatcher.RenderSection> it = queued.iterator(); it.hasNext();) {
                SectionRenderDispatcher.RenderSection section = it.next();
                if (!section.isDirty()) {
                    it.remove();
                } else if (level.getLightEngine().lightOnInSection(SectionPos.of(section.getOrigin()))) {
                    section.rebuildSectionAsync(dispatcher, cache);
                    section.setNotDirty();
                    it.remove();
                }
            }
        }
    }

    /** The entries over the renderer's {@code visibleSections}: every change is written back (the sections of the entries, in order). */
    static final class Live extends ObjectArrayList<ClientRenderChunkInfo1201> {
        private final ObjectArrayList<SectionRenderDispatcher.RenderSection> sections;
        private final boolean ready;
        /** Nesting of this list's own calls (a bulk change may run single ones): written back once, when the outermost returns. */
        private int depth;

        Live(ObjectArrayList<SectionRenderDispatcher.RenderSection> sections) {
            this.sections = sections;
            if (sections != null) {
                ensureCapacity(sections.size());
                for (SectionRenderDispatcher.RenderSection s : sections) super.add(new ClientRenderChunkInfo1201(s));
            }
            this.ready = true;
        }

        private void enter() {
            depth++;
        }

        private void writeBack() {
            if (--depth > 0 || !ready || sections == null) return;
            sections.clear();
            for (int i = 0; i < size; i++) {
                ClientRenderChunkInfo1201 info = super.get(i); // the backing array is an Object[]: read by element
                if (info != null && info.chunk != null) sections.add(info.chunk);
            }
        }

        @Override
        public boolean add(ClientRenderChunkInfo1201 k) {
            enter();
            boolean r = super.add(k);
            writeBack();
            return r;
        }

        @Override
        public void add(int index, ClientRenderChunkInfo1201 k) {
            enter();
            super.add(index, k);
            writeBack();
        }

        @Override
        public boolean addAll(Collection<? extends ClientRenderChunkInfo1201> c) {
            enter();
            boolean r = super.addAll(c);
            writeBack();
            return r;
        }

        @Override
        public boolean addAll(int index, Collection<? extends ClientRenderChunkInfo1201> c) {
            enter();
            boolean r = super.addAll(index, c);
            writeBack();
            return r;
        }

        @Override
        public void addElements(int index, ClientRenderChunkInfo1201[] a, int offset, int length) {
            enter();
            super.addElements(index, a, offset, length);
            writeBack();
        }

        @Override
        public ClientRenderChunkInfo1201 set(int index, ClientRenderChunkInfo1201 k) {
            enter();
            ClientRenderChunkInfo1201 r = super.set(index, k);
            writeBack();
            return r;
        }

        @Override
        public ClientRenderChunkInfo1201 remove(int index) {
            enter();
            ClientRenderChunkInfo1201 r = super.remove(index);
            writeBack();
            return r;
        }

        @Override
        public boolean remove(Object k) {
            enter();
            boolean r = super.remove(k);
            writeBack();
            return r;
        }

        @Override
        public boolean removeAll(Collection<?> c) {
            enter();
            boolean r = super.removeAll(c);
            writeBack();
            return r;
        }

        @Override
        public boolean removeIf(Predicate<? super ClientRenderChunkInfo1201> filter) {
            enter();
            boolean r = super.removeIf(filter);
            writeBack();
            return r;
        }

        @Override
        public void removeElements(int from, int to) {
            enter();
            super.removeElements(from, to);
            writeBack();
        }

        @Override
        public void size(int size) {
            enter();
            super.size(size);
            writeBack();
        }

        @Override
        public void clear() {
            enter();
            super.clear();
            writeBack();
        }
    }
}
