package me.totalfreedom.mixins.mixin.count;

import me.totalfreedom.mixins.nbt.ContainerNbtGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.resources.DelegatingOps$DelegateListBuilder")
public abstract class DelegateListBuilderMixin
{
    @Inject(
        method = "add(Lcom/mojang/serialization/DataResult;)Lcom/mojang/serialization/ListBuilder;",
        at = @At("HEAD")
    )
    private void tfm$countAdd(final CallbackInfoReturnable<Object> cir)
    {
        ContainerNbtGuard.countTag();
    }
}
