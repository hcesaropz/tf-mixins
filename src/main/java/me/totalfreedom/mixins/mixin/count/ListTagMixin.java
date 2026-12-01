package me.totalfreedom.mixins.mixin.count;

import me.totalfreedom.mixins.nbt.ContainerNbtGuard;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ListTag.class)
public abstract class ListTagMixin
{
    @Shadow
    public abstract int size();

    @Inject(method = "add(ILnet/minecraft/nbt/Tag;)V", at = @At("HEAD"))
    private void tfm$countAdd(final int index, final Tag element, final CallbackInfo ci)
    {
        ContainerNbtGuard.countTag();
    }

    @Inject(method = "copy()Lnet/minecraft/nbt/ListTag;", at = @At("HEAD"))
    private void tfm$countCopy(final CallbackInfoReturnable<ListTag> cir)
    {
        ContainerNbtGuard.countBulk(this.size() + 1);
    }
}
