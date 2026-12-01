package me.totalfreedom.mixins.mixin.codec;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.List;
import java.util.Optional;
import me.totalfreedom.mixins.nbt.NbtBudget;
import me.totalfreedom.mixins.nbt.RegistrySetRefuseMessage;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.codec.HolderSetCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HolderSetCodec.class)
public abstract class HolderSetCodecMixin
{
    @Unique
    private static final Logger tfm$LOGGER = LoggerFactory.getLogger("tf-mixins");

    @Redirect(
        method = "directCodec(Lcom/mojang/serialization/Codec;Z)Lcom/mojang/serialization/Codec;",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/serialization/Codec;listOf()Lcom/mojang/serialization/Codec;"
        )
    )
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Codec tfm$boundedHomogenousListOf(final Codec elementCodec)
    {
        return elementCodec.listOf(0, NbtBudget.MAX_REGISTRY_SET_ENTRIES);
    }

    @Inject(
        method = "encode(Lnet/minecraft/core/HolderSet;Lcom/mojang/serialization/DynamicOps;Ljava/lang/Object;)Lcom/mojang/serialization/DataResult;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void tfm$capRegistrySetEncode(
        final HolderSet<?> input,
        final DynamicOps<?> ops,
        final Object prefix,
        final CallbackInfoReturnable<DataResult<?>> cir
    )
    {
        final Either<?, ? extends List<?>> either = input.unwrap();
        final Optional<? extends List<?>> right = either.right();
        if (right.isPresent())
        {
            final int size = right.get().size();
            if (size > NbtBudget.MAX_REGISTRY_SET_ENTRIES)
            {
                cir.setReturnValue(tfm$refuse("encode", size));
            }
        }
    }

    @Unique
    private static DataResult<?> tfm$refuse(final String action, final int size)
    {
        tfm$LOGGER.warn(
            "tf-mixins: refusing to {} registry-set with {} entries (max {})",
            action,
            size,
            NbtBudget.MAX_REGISTRY_SET_ENTRIES
        );
        return DataResult.error(new RegistrySetRefuseMessage(action, size));
    }
}
