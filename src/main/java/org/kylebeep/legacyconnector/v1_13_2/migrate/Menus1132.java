package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Containers of 1.13.2 mods. 1.13 had no menu types: {@code NetworkHooks.openGui(player, IInteractionObject, data)} made the container on the server and
 * sent the object's GUI id, and the client asked the mod's {@code GUIFACTORY} extension point for a screen, which made its own container. Here such a
 * container opens through one menu type of the layer, whose packet carries the id and the mod's data ({@code ClientMenus1132} is the client half).
 * <p>
 * A 1.13 container's {@code super()} knows neither a type nor its window id: the opening code records both for this thread and the constructor row
 * (forward/1.13.2/mc-calls.tsv) reads them. A container made outside an opening (a crafting helper) has no type and id 0, like the game's own inventory menu.
 */
public final class Menus1132 {
    private record Opening(int id) {}

    private static final ThreadLocal<Opening> OPENING = new ThreadLocal<>();
    private static final Map<String, Supplier<?>> GUI_FACTORIES = new ConcurrentHashMap<>();
    private static volatile MenuType<AbstractContainerMenu> type;

    private Menus1132() {}

    public static void setMenuType(MenuType<AbstractContainerMenu> menuType) {
        type = menuType;
    }

    public static MenuType<AbstractContainerMenu> layerType() {
        return type;
    }

    /** The menu type for a 1.13 container being constructed now. */
    public static MenuType<?> type() {
        return OPENING.get() == null ? null : type;
    }

    /** The window id for a 1.13 container being constructed now. */
    public static int id() {
        Opening opening = OPENING.get();
        return opening == null ? 0 : opening.id();
    }

    static <T> T opening(int id, Supplier<T> make) {
        Opening outer = OPENING.get();
        OPENING.set(new Opening(id));
        try {
            return make.get();
        } finally {
            if (outer == null) OPENING.remove();
            else OPENING.set(outer);
        }
    }

    public static void openGui(ServerPlayer player, InteractionObject1132 object) {
        openGui(player, object, (Consumer<FriendlyByteBuf>) null);
    }

    public static void openGui(ServerPlayer player, InteractionObject1132 object, BlockPos pos) {
        openGui(player, object, (FriendlyByteBuf buf) -> buf.writeBlockPos(pos));
    }

    public static void openGui(ServerPlayer player, InteractionObject1132 object, Consumer<FriendlyByteBuf> data) {
        String guiId = object.func_174875_k();
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                Component name = object.getDisplayName();
                return name == null ? Component.empty() : name;
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player opener) {
                return opening(id, () -> object.func_174876_a(inventory, opener));
            }
        }, buf -> {
            buf.writeUtf(guiId);
            if (data != null) data.accept(buf);
        });
    }

    /** The layer menu type's client factory. */
    public static AbstractContainerMenu clientMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return ClientMenus1132.menu(id, inventory, buf);
    }

    /** {@code registerExtensionPoint(ExtensionPoint.GUIFACTORY, supplier)}. */
    public static void registerGuiFactory(String modId, Supplier<?> factory) {
        GUI_FACTORIES.put(modId, factory);
    }

    @SuppressWarnings("unchecked")
    static Function<OpenContainer1132, Object> guiFactory(String modId) {
        Supplier<?> supplier = GUI_FACTORIES.get(modId);
        return supplier == null ? null : (Function<OpenContainer1132, Object>) supplier.get();
    }

    // ------------------------------------------------------------------ IInventory's synchronized fields (gone in 1.14)

    /** A 1.13 inventory class with {@code getField(id)}. */
    public interface FieldGetter {
        int func_174887_a_(int id);
    }

    /** A 1.13 inventory class with {@code setField(id, value)}. */
    public interface FieldSetter {
        void func_174885_b(int id, int value);
    }

    /** A 1.13 inventory class with {@code getFieldCount()}. */
    public interface FieldCounter {
        int func_174890_g();
    }

    public static int getField(Container inventory, int id) {
        return inventory instanceof FieldGetter fields ? fields.func_174887_a_(id) : 0;
    }

    public static void setField(Container inventory, int id, int value) {
        if (inventory instanceof FieldSetter fields) fields.func_174885_b(id, value);
    }

    public static int getFieldCount(Container inventory) {
        return inventory instanceof FieldCounter fields ? fields.func_174890_g() : 0;
    }
}
