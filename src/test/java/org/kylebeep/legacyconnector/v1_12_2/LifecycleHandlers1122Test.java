package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.Mod;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.junit.jupiter.api.Test;

/** Which methods get a 1.12.2 mod's lifecycle events: FML asked the mod class only, not its superclasses. */
class LifecycleHandlers1122Test {
    static class Base {
        @Mod.EventHandler public final void basePreInit(FMLPreInitializationEvent event) {}
    }
    static class Main extends Base {
        @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) { basePreInit(event); }
    }

    @Test void aSuperclassHandlerRunsOnlyWhenTheModCallsIt() {
        assertEquals(List.of("preInit"), LifecycleHandlers1122.of(Main.class, false).stream().map(Method::getName).toList());
    }

    static class OverrideBase {
        @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) {}
    }
    static class Overriding extends OverrideBase {
        @Override @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) { super.preInit(event); }
    }

    @Test void anOverrideAnnotatedInBothClassesIsOneHandler() {
        List<Method> found = LifecycleHandlers1122.of(Overriding.class, false);
        assertEquals(1, found.size());
        assertEquals(Overriding.class, found.get(0).getDeclaringClass());
    }

    /** What scalac writes for {@code object Module extends OverrideBase}. */
    static class Module {
        @Mod.EventHandler public static void preInit(FMLPreInitializationEvent event) { Module$.MODULE$.preInit(event); }
        @Mod.EventHandler public static void own(FMLPreInitializationEvent event) { Module$.MODULE$.own(event); }
    }
    static class Module$ extends OverrideBase {
        public static final Module$ MODULE$ = new Module$();
        @Mod.EventHandler public void own(FMLPreInitializationEvent event) {}
    }

    @Test void aHandlerAScalaObjectInheritsRunsThroughItsForwarder() {
        List<Method> found = LifecycleHandlers1122.of(Module$.class, false);
        assertEquals(List.of("own", "preInit"), found.stream().map(Method::getName).sorted().toList());
        for (Method m : found) assertEquals(m.getName().equals("own") ? Module$.class : Module.class, m.getDeclaringClass());
    }
}
