package me.totalfreedom.mixins.mixin.count;

import me.totalfreedom.mixins.nbt.ContainerNbtGuard;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NbtOps.class)
public abstract class NbtOpsMixin
{
    @Inject(method = "createList(Ljava/util/stream/Stream;)Lnet/minecraft/nbt/Tag;", at = @At("RETURN"))
    private void tfm$countCreateList(final CallbackInfoReturnable<Tag> cir)
    {
        if (cir.getReturnValue() instanceof ListTag list)
        {
            ContainerNbtGuard.countBulk(list.size());
        }
    }
}
