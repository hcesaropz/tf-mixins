package me.totalfreedom.mixins.mixin.fix;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BlockEntity.class)
public abstract class BlockEntityOwnerMixin
{
    @ModifyArg(
        method = "getOwner()Lorg/bukkit/inventory/InventoryHolder;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;getOwner(Z)Lorg/bukkit/inventory/InventoryHolder;"
        )
    )
    private boolean tfm$ownerWithoutSnapshot(final boolean useSnapshot)
    {
        return false;
    }
}