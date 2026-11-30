package me.totalfreedom.mixins.mixin.item;

import me.totalfreedom.mixins.nbt.ItemSaveGuard;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockEntity.class)
public abstract class BlockEntitySaveContextMixin
{
    @Shadow
    protected abstract void saveAdditional(ValueOutput output);

    @Redirect(
        method = {
            "saveWithoutMetadata(Lnet/minecraft/world/level/storage/ValueOutput;)V",
            "saveCustomOnly(Lnet/minecraft/world/level/storage/ValueOutput;)V"
        },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;saveAdditional(Lnet/minecraft/world/level/storage/ValueOutput;)V"
        )
    )
    private void tfm$trackSavingBlockEntity(final BlockEntity self, final ValueOutput output)
    {
        final Object previous = ItemSaveGuard.enterSaver(self);
        try
        {
            this.saveAdditional(output);
        }
        finally
        {
            ItemSaveGuard.exitSaver(previous);
        }
    }
}
