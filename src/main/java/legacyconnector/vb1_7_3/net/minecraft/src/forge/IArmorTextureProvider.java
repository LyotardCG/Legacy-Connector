package legacyconnector.vb1_7_3.net.minecraft.src.forge;

/** Forge 1.0: an armor item that names the file it is drawn with when worn, instead of ModLoader's {@code armor/<prefix>_1.png}. */
public interface IArmorTextureProvider {
    String getArmorTextureFile();
}
