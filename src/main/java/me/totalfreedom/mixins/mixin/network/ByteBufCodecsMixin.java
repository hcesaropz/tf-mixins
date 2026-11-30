package me.totalfreedom.mixins.mixin.network;

import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.network.codec.ByteBufCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ByteBufCodecs.class)
public interface ByteBufCodecsMixin
{
    @ModifyVariable(
        method = "readCount(Lio/netty/buffer/ByteBuf;I)I",
        at = @At("HEAD"),
        argsOnly = true,
        index = 1
    )
    private static int tfm$capNetworkCollection(final int maxSize)
    {
        return Math.min(maxSize, NbtBudget.MAX_NETWORK_COLLECTION);
    }
}
