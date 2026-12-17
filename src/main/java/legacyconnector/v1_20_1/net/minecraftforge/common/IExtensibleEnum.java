package legacyconnector.v1_20_1.net.minecraftforge.common;

/**
 * Forge 1.20.1's marker for enums that Forge's launch-time transformer let other mods add constants to (the enum declares a static {@code create(...)} the
 * transformer fills in). NeoForge 1.21.1 extends enums through a data file instead and has no such transformer, so the loader fills in the {@code create}
 * methods of a mod's own extensible enum ({@code ExtensibleEnumCreate1201}, runtime {@code ExtensibleEnums1201}): constants other mods add to it are
 * created, as on Forge.
 */
public interface IExtensibleEnum {
}
