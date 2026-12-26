package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.*;

/**
 * The server's command manager. Legacy mods cast {@code server.getCommandManager()} to this class to call {@code registerCommand}
 * (the vanilla type is {@code ServerCommandManager extends CommandHandler}); the server's handler is an instance of it.
 */
public class ServerCommandManager extends CommandHandler {
    public ServerCommandManager() {
        super();
        // 1.12 made vanilla commands visible to mods through getCommands(). The modern
        // dispatcher already owns these names, so keep local views without re-registering them.
        for (ICommand command : new ICommand[] {
                new CommandTime(), new CommandGameMode(), new CommandDifficulty(), new CommandDefaultGameMode(), new CommandKill(),
                new CommandToggleDownfall(), new CommandWeather(), new CommandXP(), new CommandTP(), new CommandTeleport(), new CommandGive(),
                new CommandReplaceItem(), new CommandStats(), new CommandEffect(), new CommandEnchant(), new CommandParticle(), new CommandEmote(),
                new CommandShowSeed(), new CommandHelp(), new CommandDebug(), new CommandMessage(), new CommandBroadcast(),
                new CommandSetSpawnpoint(), new CommandSetDefaultSpawnpoint(), new CommandGameRule(), new CommandClearInventory(),
                new CommandTestFor(), new CommandSpreadPlayers(), new CommandPlaySound(), new CommandScoreboard(), new CommandExecuteAt(),
                new CommandTrigger(), new AdvancementCommand(), new RecipeCommand(), new CommandSummon(), new CommandSetBlock(), new CommandFill(),
                new CommandClone(), new CommandCompare(), new CommandBlockData(), new CommandTestForBlock(), new CommandMessageRaw(),
                new CommandWorldBorder(), new CommandTitle(), new CommandEntityData(), new CommandStopSound(), new CommandLocate(),
                new CommandReload(), new CommandFunction(), new CommandPublishLocalServer(), new CommandOp(), new CommandDeOp(), new CommandStop(),
                new CommandSaveAll(), new CommandSaveOff(), new CommandSaveOn(), new CommandBanIp(), new CommandPardonIp(), new CommandBanPlayer(),
                new CommandListBans(), new CommandPardonPlayer(), new CommandServerKick(), new CommandListPlayers(), new CommandWhitelist(),
                new CommandSetPlayerTimeout()}) mcc$addView(command);
    }
}
