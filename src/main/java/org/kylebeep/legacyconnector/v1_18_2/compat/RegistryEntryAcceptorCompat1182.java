package org.kylebeep.legacyconnector.v1_18_2.compat;

import java.lang.reflect.Method;
import org.kylebeep.legacyconnector.util.Declared;
import org.kylebeep.legacyconnector.v1_18_2.Registry1182;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MOD-SPECIFIC (SuperMartijn642's Core Lib, Forge 1.18.2; mod id {@code supermartijn642corelib}). Remove when its mixin target is emulated.
 * <p>
 * The library fills the static fields its mods mark with {@code @RegistryEntryAcceptor} (Trash Cans, Item Collectors, Entangled, Simple Magnets...:
 * their blocks, block entity types, menus) from a mixin into Forge 40's {@code GameData.postRegistryEventDispatch}, which calls
 * {@code RegistryEntryAcceptor.Handler.onRegisterEvent(event)} once every mod has had a registry's event. NeoForge has no such method, so the mixin is
 * dropped and the fields stay null: the block entity types and block items built from them fail. This calls the library's own handler at the same point
 * of the layer's 1.18.2 dispatch ({@link Registry1182#afterDispatch}).
 */
public final class RegistryEntryAcceptorCompat1182 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Compat");
    private static final String MOD_ID = "supermartijn642corelib";
    private static final String HANDLER = "com.supermartijn642.core.registry.RegistryEntryAcceptor$Handler";

    private RegistryEntryAcceptorCompat1182() {}

    public static void install() {
        if (net.minecraftforge.fml.ModList.get() == null || !net.minecraftforge.fml.ModList.get().isLoaded(MOD_ID)) return;
        Method handler;
        try {
            Class<?> c = Class.forName(HANDLER, true, RegistryEntryAcceptorCompat1182.class.getClassLoader());
            handler = null;
            for (Method m : Declared.publicMethods(c)) {
                if (m.getName().equals("onRegisterEvent") && m.getParameterCount() == 1) handler = m;
            }
            if (handler == null) {
                LOG.warn("{}: no RegistryEntryAcceptor.Handler.onRegisterEvent; its annotated fields stay unfilled", MOD_ID);
                return;
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            LOG.warn("{}: cannot reach its registry entry acceptor handler: {}", MOD_ID, e.toString());
            return;
        }
        Method call = handler;
        Registry1182.afterDispatch(event -> {
            if (!call.getParameterTypes()[0].isInstance(event)) return;
            try {
                call.invoke(null, event);
            } catch (ReflectiveOperationException e) {
                LOG.warn("{}: its registry entry acceptor handler failed", MOD_ID, e.getCause() != null ? e.getCause() : e);
            }
        });
        LOG.info("{}: registry entry acceptors are filled after each 1.18.2 registry event (its GameData mixin has no target)", MOD_ID);
    }
}
