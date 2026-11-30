package me.totalfreedom.mixins.mixin.item;

import me.totalfreedom.mixins.nbt.ItemSaveGuard;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PlayerEnderChestContainer.class)
public abstract class PlayerEnderChestContainerMixin
{
    @Shadow
    @Final
    private Player owner;

    @Redirect(
        method = "storeAsSlots(Lnet/minecraft/world/level/storage/ValueOutput$TypedOutputList;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/ValueOutput$TypedOutputList;add(Ljava/lang/Object;)V"
        )
    )
    @SuppressWarnings("rawtypes")
    private void tfm$guardEnderChestItem(final ValueOutput.TypedOutputList output, final Object value)
    {
        ItemSaveGuard.playerAdd(output, value, this.owner, "ender chest");
    }
}
