package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /replaceitem block|entity ... <slot> <item> [amount] [data] [tag]}: run as the modern {@code /item replace} ({@code OldCommandLine}). */
public class CommandReplaceItem extends ServerCommandDelegate {
    /** 1.12's slot names and their slot numbers (mods add their own names here for tab completion). */
    private static final java.util.Map<String, Integer> SHORTCUTS = new java.util.HashMap<>();

    static {
        for (int i = 0; i < 54; i++) SHORTCUTS.put("slot.container." + i, i);
        for (int i = 0; i < 9; i++) SHORTCUTS.put("slot.hotbar." + i, i);
        for (int i = 0; i < 27; i++) SHORTCUTS.put("slot.inventory." + i, 9 + i);
        for (int i = 0; i < 27; i++) SHORTCUTS.put("slot.enderchest." + i, 200 + i);
        for (int i = 0; i < 8; i++) SHORTCUTS.put("slot.villager." + i, 300 + i);
        for (int i = 0; i < 15; i++) SHORTCUTS.put("slot.horse." + i, 500 + i);
        SHORTCUTS.put("slot.weapon", 98);
        SHORTCUTS.put("slot.weapon.mainhand", 98);
        SHORTCUTS.put("slot.weapon.offhand", 99);
        SHORTCUTS.put("slot.armor.head", 103);
        SHORTCUTS.put("slot.armor.chest", 102);
        SHORTCUTS.put("slot.armor.legs", 101);
        SHORTCUTS.put("slot.armor.feet", 100);
        SHORTCUTS.put("slot.horse.saddle", 400);
        SHORTCUTS.put("slot.horse.armor", 401);
        SHORTCUTS.put("slot.horse.chest", 499);
    }

    public CommandReplaceItem() {
        super("replaceitem", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return args.length > 0 && "entity".equals(args[0]) && index == 1;
    }

    @Override
    public void execute(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        String kind = args.length == 0 ? "" : args[0];
        if (!kind.equals("block") && !kind.equals("entity")) throw new WrongUsageException("commands.replaceitem.usage");
        if (args.length < (kind.equals("block") ? 6 : 4)) throw new WrongUsageException("commands.replaceitem." + kind + ".usage");
        super.execute(server, sender, args);
    }
}
