package org.kylebeep.legacyconnector.v1_12_2.entity;

import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartContainer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.SlotFurnaceOutput;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityLockableLoot;
import legacyconnector.v1_12_2.net.minecraft.world.ILockableContainer;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.ILootContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/**
 * The window over an inventory that 1.12.2's {@code EntityPlayerMP.displayGUIChest} opened. The client chose it by the inventory's GUI id
 * ({@code EntityPlayerSP.displayGUIChest}): a furnace, brewing stand, dispenser, hopper or shulker box, and a chest for every other id, a mod's own included,
 * with as many full rows of nine as the inventory has (40 slots are four rows).
 */
final class Windows1122 {
    private Windows1122() {}

    /** Whether the player may not open it, and is told so: a spectator before the loot is rolled, anyone without the key to a locked one. */
    static boolean refused(ServerPlayer sp, EntityPlayer player, Object inventory) {
        if (inventory instanceof ILootContainer loot && loot.getLootTable() != null && player.isSpectator()) {
            sp.displayClientMessage(Component.translatable("container.spectatorCantOpen").withStyle(ChatFormatting.RED), true);
            return true;
        }
        return false;
    }

    static boolean locked(ServerPlayer sp, EntityPlayer player, IInventory inventory) {
        if (!(inventory instanceof ILockableContainer box) || !box.isLocked() || player.canOpen(box.getLockCode()) || player.isSpectator()) return false;
        sp.displayClientMessage(Component.translatable("container.isLocked", PlayerGuis1122.displayName(inventory)), true);
        sp.playNotifySound(SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    /** {@code createContainer} rolled the loot with the player who opens it (their luck, their advancement). */
    static void loot(EntityPlayer player, IInventory inventory) {
        if (inventory instanceof TileEntityLockableLoot tile) tile.fillWithLoot(player);
        else if (inventory instanceof EntityMinecartContainer cart) cart.addLoot(player);
    }

    /**
     * The game's double chest a mod opens through its {@code InventoryLargeChest}, or null. Each half counts who looks in and asks the windows for it: it
     * knows its own container and a double one, not a view of them, so its lid stayed shut and its count went wrong.
     */
    static Container gameChests(IInventory inventory, ServerPlayer player) {
        if (!(inventory instanceof legacyconnector.v1_12_2.net.minecraft.inventory.InventoryLargeChest large)) return null;
        var chests = large.mcc$gameChests();
        if (chests != null && (Object) chests instanceof org.kylebeep.legacyconnector.mixin.CompoundContainerAccess1122 halves) {
            for (var half : new Container[] {halves.legacyconnector$first(), halves.legacyconnector$second()}) {
                if (half instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) chest.unpackLootTable(player);
            }
        }
        return chests;
    }

    static MenuConstructor window(String id, IInventory inventory, Container modern, EntityPlayer player) {
        int size = modern.getContainerSize();
        if (id.equals("minecraft:furnace") && size >= 3) {
            return (w, inv, p) -> {
                var menu = new FurnaceMenu(w, inv, modern, new Fields(inventory, 4));
                menu.slots.set(2, new Smelted(p, modern, player, menu.slots.get(2)));
                return menu;
            };
        }
        if (id.equals("minecraft:brewing_stand") && size >= 5) return (w, inv, p) -> new BrewingStandMenu(w, inv, modern, new Fields(inventory, 2));
        boolean dispenser = id.equals("minecraft:dispenser") || id.equals("minecraft:dropper");
        if (dispenser && size >= 9 || size == 9 && "container.dispenser".equals(inventory.getName())) return (w, inv, p) -> new DispenserMenu(w, inv, modern);
        if (id.equals("minecraft:shulker_box") && size >= 27) return (w, inv, p) -> new ShulkerBoxMenu(w, inv, modern);
        if (size == 5 || id.equals("minecraft:hopper") && size > 5) return (w, inv, p) -> new HopperMenu(w, inv, modern);
        int rows = Math.max(1, Math.min(6, size / 9));
        MenuType<?> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
        return (w, inv, p) -> new ChestMenu(type, w, inv, size < 9 ? PlayerGuis1122.padded(modern, 9) : modern, rows);
    }

    /** The numbers a furnace's or brewing stand's window shows; 1.12.2's {@code getField} counts them as the modern menus do. */
    private record Fields(IInventory inventory, int getCount) implements ContainerData {
        @Override
        public int get(int index) {
            return inventory.getField(index);
        }

        @Override
        public void set(int index, int value) {
            inventory.setField(index, value);
        }
    }

    /** The modern slot gets its experience from the game's own furnace only; this one gives 1.12.2's for what was taken. */
    private static final class Smelted extends FurnaceResultSlot {
        private final EntityPlayer legacy;
        private int taken;

        Smelted(Player player, Container furnace, EntityPlayer legacy, Slot replaced) {
            super(player, furnace, replaced.getContainerSlot(), replaced.x, replaced.y);
            this.index = replaced.index;
            this.legacy = legacy;
        }

        @Override
        public ItemStack remove(int amount) {
            if (hasItem()) taken += Math.min(amount, getItem().getCount());
            return super.remove(amount);
        }

        @Override
        protected void onQuickCraft(ItemStack stack, int amount) {
            taken += amount;
            super.onQuickCraft(stack, amount);
        }

        @Override
        protected void checkTakeAchievements(ItemStack stack) {
            super.checkTakeAchievements(stack);
            SlotFurnaceOutput.mcc$experience(legacy, Stacks1122.fromModern(stack), taken);
            taken = 0;
        }
    }
}
