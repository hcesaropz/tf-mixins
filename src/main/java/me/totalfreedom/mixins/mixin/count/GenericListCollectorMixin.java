package me.totalfreedom.mixins.mixin.count;

import me.totalfreedom.mixins.nbt.ContainerNbtGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.nbt.NbtOps$GenericListCollector")
public abstract class GenericListCollectorMixin
{
    @Inject(method = "accept(Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/NbtOps$ListCollector;", at = @At("HEAD"))
    private void tfm$countAccept(final CallbackInfoReturnable<Object> cir)
    {
        ContainerNbtGuard.countTag();
    }
}
