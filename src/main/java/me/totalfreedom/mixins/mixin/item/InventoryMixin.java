package me.totalfreedom.mixins.mixin.item;

import me.totalfreedom.mixins.nbt.ItemSaveGuard;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Inventory.class)
public abstract class InventoryMixin
{
    @Shadow
    @Final
    public Player player;

    @Redirect(
        method = "save(Lnet/minecraft/world/level/storage/ValueOutput$TypedOutputList;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/ValueOutput$TypedOutputList;add(Ljava/lang/Object;)V"
        )
    )
    @SuppressWarnings("rawtypes")
    private void tfm$guardPlayerItem(final ValueOutput.TypedOutputList output, final Object value)
    {
        ItemSaveGuard.playerAdd(output, value, this.player, "inventory");
    }
}
