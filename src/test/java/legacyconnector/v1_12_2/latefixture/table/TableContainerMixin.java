package legacyconnector.v1_12_2.latefixture.table;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerEnchantment;
import legacyconnector.v1_12_2.net.minecraft.inventory.IContainerListener;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.Slot;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a 1.12.2 mod does to the enchanting container (#717): slots and values of its own, other tokens than lapis, other offers. */
@Mixin(ContainerEnchantment.class)
public abstract class TableContainerMixin {
    private static final String MC = "Llegacyconnector/v1_12_2/net/minecraft/";
    @Shadow
    public int[] worldClue;
    @Shadow
    @Final
    private Random rand;

    @WrapOperation(method = "<init>(" + MC + "entity/player/InventoryPlayer;" + MC + "world/World;" + MC + "util/math/BlockPos;)V", at = @At(value = "INVOKE",
            target = MC + "inventory/ContainerEnchantment;addSlotToContainer(" + MC + "inventory/Slot;)" + MC + "inventory/Slot;", ordinal = 1))
    private Slot table$lapisSlot(ContainerEnchantment self, Slot slot, Operation<Slot> original) {
        return original.call(self, slot);
    }

    @Inject(method = "<init>(" + MC + "entity/player/InventoryPlayer;" + MC + "world/World;" + MC + "util/math/BlockPos;)V", at = @At("TAIL"))
    private void table$slots(InventoryPlayer inventory, World world, BlockPos pos, CallbackInfo ci) {
        System.out.println(pos);
    }

    @Inject(method = "broadcastData", at = @At("RETURN"))
    private void table$send(IContainerListener listener, CallbackInfo ci) {
        System.out.println(listener);
    }

    @Inject(method = "updateProgressBar", at = @At("HEAD"), cancellable = true)
    private void table$receive(int id, int data, CallbackInfo ci) {
        if (id > 9) ci.cancel();
    }

    @Inject(method = "onCraftMatrixChanged", at = @At(value = "INVOKE", target = MC + "inventory/IInventory;getStackInSlot(I)" + MC + "item/ItemStack;"))
    private void table$token(IInventory inventory, CallbackInfo ci) {
        System.out.println(inventory);
    }

    @Inject(method = "onCraftMatrixChanged", at = @At(value = "FIELD", target = MC + "inventory/ContainerEnchantment;worldClue:[I", ordinal = 2))
    private void table$reset(IInventory inventory, CallbackInfo ci) {
        System.out.println(worldClue);
    }

    @ModifyExpressionValue(method = "onCraftMatrixChanged", at = @At(value = "INVOKE", target = MC + "item/ItemStack;isItemEnchantable()Z"))
    private boolean table$upgradeable(boolean enchantable, @Local(name = "itemstack") ItemStack target) {
        return enchantable || target.isItemEnchanted();
    }

    @ModifyExpressionValue(method = "onCraftMatrixChanged", at = @At(value = "FIELD", target = MC + "world/World;isRemote:Z"))
    private boolean table$remote(boolean remote) {
        return remote;
    }

    @ModifyVariable(method = "onCraftMatrixChanged", at = @At("STORE"), name = "power")
    private float table$power(float power) {
        return power;
    }

    @Inject(method = "onCraftMatrixChanged", at = @At(value = "FIELD", target = MC + "inventory/ContainerEnchantment;rand:Ljava/util/Random;", ordinal = 0), cancellable = true)
    private void table$offers(IInventory inventory, CallbackInfo ci) {
        if (rand == null) ci.cancel();
    }

    @WrapOperation(method = "enchantItem", at = @At(value = "INVOKE", target = MC + "item/ItemStack;isEmpty()Z", ordinal = 0))
    private boolean table$upgrade(ItemStack token, Operation<Boolean> original, @Local(name = "itemstack") ItemStack target,
            @Local(name = "itemstack1") ItemStack second, @Local(argsOnly = true) int id) {
        return original.call(token) || target == second && id == 0;
    }

    @Inject(method = "transferStackInSlot", at = @At(value = "INVOKE", target = MC + "item/ItemStack;getItem()" + MC + "item/Item;", ordinal = 0), cancellable = true)
    private void table$move(EntityPlayer player, int index, CallbackInfoReturnable<ItemStack> cir, @Local(name = "itemstack1") ItemStack stack) {
        if (stack == null) cir.setReturnValue(ItemStack.EMPTY);
    }
}
