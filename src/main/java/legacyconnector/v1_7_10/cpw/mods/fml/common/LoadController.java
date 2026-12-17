package legacyconnector.v1_7_10.cpw.mods.fml.common;

/** FML's mod load controller; coremod containers receive one when they register their event bus. */
public class LoadController {
    /** FML's lifecycle bus (one for the game); the lifecycle posts its events to it too (see Loader's coremod buses). */
    private static final com.google.common.eventbus.EventBus MASTER = new com.google.common.eventbus.EventBus("FMLMainChannel");
    private final com.google.common.eventbus.EventBus masterChannel = MASTER;

    public static com.google.common.eventbus.EventBus mcc$master() {
        return MASTER;
    }

    public LoadController() {
    }

    /** A mod reports an error while loading: logged against the mod (the layer decides itself whether the pack still starts). */
    public void errorOccurred(ModContainer mod, Throwable error) {
        String id = mod == null ? "unknown" : mod.getModId();
        org.apache.logging.log4j.LogManager.getLogger("LegacyConnector").error("Mod {} reported a loading error", id, error);
    }
}
