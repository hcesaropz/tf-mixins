package me.totalfreedom.mixins.mixin.item;

import me.totalfreedom.mixins.nbt.ContainerNbtGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.util.EncoderCache$Key")
public abstract class EncoderCacheKeyMixin
{
    @Inject(method = "hashCode()I", at = @At("HEAD"), cancellable = true)
    private void tfm$cheapHashWhileGuarded(final CallbackInfoReturnable<Integer> cir)
    {
        if (ContainerNbtGuard.isActive())
        {
            cir.setReturnValue(System.identityHashCode(this));
        }
    }

    @Inject(method = "equals(Ljava/lang/Object;)Z", at = @At("HEAD"), cancellable = true)
    private void tfm$cheapEqualsWhileGuarded(final Object other, final CallbackInfoReturnable<Boolean> cir)
    {
        if (ContainerNbtGuard.isActive())
        {
            cir.setReturnValue(this == other);
        }
    }
}
