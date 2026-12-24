package legacyconnector.v1_20_1.net.minecraftforge.client;

import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforgespi.language.IModInfo;

/**
 * Forge 1.20.1's {@code ConfigScreenHandler} (the query side of the config screen extension point; NeoForge 1.21.1 has
 * {@code IConfigScreenFactory.getForMod}). The nested {@link ConfigScreenHandler$ConfigScreenFactory} is what a 1.20.1 mod registers; the client setup
 * re-registers it as {@code IConfigScreenFactory}, so a hosted mod's factory shows in NeoForge's mod list, and this query answers both for hosted and
 * native mods.
 */
public final class ConfigScreenHandler {
    private ConfigScreenHandler() {}

    /** The factory building {@code selectedMod}'s config screen from the game and the parent screen, empty when the mod has none. */
    public static Optional<BiFunction<Minecraft, Screen, Screen>> getScreenFactoryFor(IModInfo selectedMod) {
        if (selectedMod == null) return Optional.empty();
        // a hosted mod's own registration first (it may be asked before the client setup copied it over)
        Optional<BiFunction<Minecraft, Screen, Screen>> hosted = ModList.get().getModContainerById(selectedMod.getModId())
                .flatMap(c -> c.getCustomExtension(ConfigScreenHandler$ConfigScreenFactory.class))
                .map(ConfigScreenHandler$ConfigScreenFactory::screenFunction);
        if (hosted.isPresent()) return hosted;
        return IConfigScreenFactory.getForMod(selectedMod).map(factory -> (minecraft, parent) ->
                ModList.get().getModContainerById(selectedMod.getModId()).map(c -> factory.createScreen(c, parent)).orElse(null));
    }
}
