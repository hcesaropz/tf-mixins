package me.totalfreedom.mixins.mixin.item;

import com.mojang.serialization.Codec;
import me.totalfreedom.mixins.nbt.GuardBypassCodec;
import net.minecraft.util.EncoderCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EncoderCache.class)
public abstract class EncoderCacheMixin
{
    @Inject(
        method = "wrap(Lcom/mojang/serialization/Codec;)Lcom/mojang/serialization/Codec;",
        at = @At("RETURN"),
        cancellable = true
    )
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void tfm$bypassCacheWhileGuarded(final Codec codec, final CallbackInfoReturnable<Codec> cir)
    {
        cir.setReturnValue(new GuardBypassCodec(codec, cir.getReturnValue()));
    }
}
