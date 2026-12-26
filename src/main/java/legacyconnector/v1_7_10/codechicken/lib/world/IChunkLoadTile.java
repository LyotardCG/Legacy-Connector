package legacyconnector.v1_7_10.codechicken.lib.world;

/** A tile entity that wants to know when its chunk has been loaded. */
public interface IChunkLoadTile {
    void onChunkLoad();
}
