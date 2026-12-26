package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.EntityViewSearch.OwnViews;
import org.kylebeep.legacyconnector.core.EntityViewSearch.Wanted;
import somemod.entity.ModEntities;

/** Counts the views a search by legacy class makes or looks up, not its time. */
public class EntityViewSearchTest {
    /** The shim's classes. */
    public static class Base {}

    public static class Living extends Base {}

    public static class Item extends Base {}

    /** The game's entities. */
    static class Modern {
        final Base legacy;

        Modern(Base legacy) {
            this.legacy = legacy;
        }
    }

    static class ModernLiving extends Modern {
        ModernLiving(Base legacy) {
            super(legacy);
        }
    }

    static class Host extends ModernLiving {
        Host(Base legacy) {
            super(legacy);
        }
    }

    private int views;
    private final EntityViewSearch.Views<Modern, Base> shim = new EntityViewSearch.Views<>() {
        @Override
        public Base hosted(Modern modern) {
            return modern instanceof Host ? modern.legacy : null;
        }

        @Override
        public Base view(Modern modern) {
            views++;
            return modern.legacy;
        }
    };

    /** 100 vanilla mobs, 149 items and 20 hosted mod mobs, one of them a sentry. */
    private static List<Object> box(Base sentry) {
        List<Object> out = new ArrayList<>();
        for (int i = 0; i < 100; i++) out.add(new ModernLiving(new Living()));
        for (int i = 0; i < 149; i++) out.add(new Modern(new Item()));
        for (int i = 0; i < 19; i++) out.add(new Host(new ModEntities.OwnPlayer()));
        out.add(new Host(sentry));
        return out;
    }

    @Test
    void aModsOwnClassNeedsNoViewOfAnythingElse() {
        var sentry = new ModEntities.BigSentry();
        var found = box(sentry);
        boolean hostsOnly = new OwnViews().none(ModEntities.Sentry.class);
        EntityViewSearch.keep(found, ModEntities.Sentry.class, new Wanted(ModernLiving.class, hostsOnly), shim, null, null);
        assertEquals(List.of(sentry), found);
        assertEquals(0, views);
    }

    @Test
    void livingEntitiesNeedNoViewOfItems() {
        var found = box(new ModEntities.Sentry());
        EntityViewSearch.keep(found, Living.class, new Wanted(ModernLiving.class, new OwnViews().none(Living.class)), shim, null, null);
        assertEquals(120, found.size());
        assertEquals(100, views); // the vanilla mobs; the hosted ones have their object at hand
    }

    @Test
    void theFilterSeesTheAskedClassOnlyAndInOrder() {
        var a = new Living();
        var b = new Living();
        var c = new Living();
        List<Object> found = new ArrayList<>(List.of(new ModernLiving(a), new Modern(new Item()), new ModernLiving(b), new Host(c)));
        List<Object> asked = new ArrayList<>();
        EntityViewSearch.keep(found, Living.class, new Wanted(ModernLiving.class, false), shim, a, e -> {
            asked.add(e);
            return e != b;
        });
        assertEquals(List.of(b, c), asked);
        assertEquals(1, found.size());
        assertSame(c, found.get(0));
    }

    @Test
    void aHostWithoutItsObjectYetIsViewed() {
        var view = new Living();
        List<Object> found = new ArrayList<>(List.of(new Host(null) {}));
        EntityViewSearch.Views<Modern, Base> late = new EntityViewSearch.Views<>() {
            @Override
            public Base hosted(Modern modern) {
                return null;
            }

            @Override
            public Base view(Modern modern) {
                return view;
            }
        };
        EntityViewSearch.keep(found, Living.class, new Wanted(ModernLiving.class, false), late, null, null);
        assertEquals(List.of(view), found);
    }

    @Test
    void aViewOfAModsClassIsStillFound() {
        var own = new OwnViews();
        assertTrue(own.none(ModEntities.OwnPlayer.class));
        own.note(Living.class); // the layer's own class says nothing
        own.note(ModEntities.OwnPlayer.class);
        assertFalse(own.none(ModEntities.OwnPlayer.class));
        assertTrue(own.none(ModEntities.Sentry.class));
        own.note(ModEntities.BigSentry.class);
        assertFalse(own.none(ModEntities.Sentry.class));
    }

    @Test
    void interfacesAndTheGamesClassesAskForViews() {
        var own = new OwnViews();
        assertFalse(own.none(ModEntities.Marked.class));
        assertFalse(own.none(Living.class));
        assertFalse(own.none(Object.class));
    }
}
