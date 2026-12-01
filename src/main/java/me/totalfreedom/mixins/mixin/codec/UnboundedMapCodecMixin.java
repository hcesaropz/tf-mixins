package me.totalfreedom.mixins.mixin.codec;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.UnboundedMapCodec;
import java.util.Map;
import me.totalfreedom.mixins.nbt.CompoundMapRefuseMessage;
import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.nbt.CompoundTag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(UnboundedMapCodec.class)
public abstract class UnboundedMapCodecMixin
{
    @Unique
    private static final Logger tfm$LOGGER = LoggerFactory.getLogger("tf-mixins");

    @Unique
    private static volatile long tfm$lastLogMillis;

    @Inject(
        method = "decode(Lcom/mojang/serialization/DynamicOps;Ljava/lang/Object;)Lcom/mojang/serialization/DataResult;",
        at = @At("HEAD"),
        cancellable = true
    )
    @SuppressWarnings("rawtypes")
    private void tfm$capMapDecode(
        final DynamicOps ops,
        final Object input,
        final CallbackInfoReturnable<DataResult<?>> cir
    )
    {
        final Integer size = tfm$mapSize(input);
        if (size != null && size > NbtBudget.MAX_DFU_MAP_ENTRIES)
        {
            tfm$noteRefuse(size);
            cir.setReturnValue(DataResult.error(new CompoundMapRefuseMessage(size)));
        }
    }

    @Unique
    private static Integer tfm$mapSize(final Object input)
    {
        if (input instanceof CompoundTag compound)
        {
            return compound.size();
        }
        if (input instanceof Map<?, ?> map)
        {
            return map.size();
        }
        return null;
    }

    @Unique
    private static void tfm$noteRefuse(final int size)
    {
        final long now = System.currentTimeMillis();
        if (now - tfm$lastLogMillis < 1000L)
        {
            return;
        }
        tfm$lastLogMillis = now;
        tfm$LOGGER.warn(
            "tf-mixins: refusing to decode map/compound with {} entries (max {})",
            size,
            NbtBudget.MAX_DFU_MAP_ENTRIES
        );
    }
}
