package me.totalfreedom.mixins.mixin.count;

import me.totalfreedom.mixins.nbt.ContainerNbtGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CompoundTag.class)
public abstract class CompoundTagMixin
{
    @Shadow
    public abstract int size();

    @Inject(method = "put(Ljava/lang/String;Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/Tag;", at = @At("HEAD"))
    private void tfm$countPut(final String key, final Tag value, final CallbackInfoReturnable<Tag> cir)
    {
        ContainerNbtGuard.countTag();
    }

    @Inject(method = "shallowCopy()Lnet/minecraft/nbt/CompoundTag;", at = @At("HEAD"))
    private void tfm$countShallowCopy(final CallbackInfoReturnable<CompoundTag> cir)
    {
        ContainerNbtGuard.countBulk(this.size());
    }

    @Inject(method = "copy()Lnet/minecraft/nbt/CompoundTag;", at = @At("HEAD"))
    private void tfm$countCopy(final CallbackInfoReturnable<CompoundTag> cir)
    {
        ContainerNbtGuard.countBulk(this.size() + 1);
    }
}
