package me.totalfreedom.mixins.mixin.network;

import me.totalfreedom.mixins.nbt.CreativeItemGuardCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
public abstract class ItemStackCreativeCodecMixin
{
    @ModifyVariable(
        method = "validatedStreamCodec(Lnet/minecraft/network/codec/StreamCodec;)Lnet/minecraft/network/codec/StreamCodec;",
        at = @At("HEAD"),
        argsOnly = true
    )
    private static StreamCodec<RegistryFriendlyByteBuf, ItemStack> tfm$screenCreativeItems(
        final StreamCodec<RegistryFriendlyByteBuf, ItemStack> codec
    )
    {
        return new CreativeItemGuardCodec(codec);
    }
}
