package me.totalfreedom.mixins.nbt;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public final class CreativeItemGuardCodec implements StreamCodec<RegistryFriendlyByteBuf, ItemStack>
{
    private final StreamCodec<RegistryFriendlyByteBuf, ItemStack> inner;

    public CreativeItemGuardCodec(final StreamCodec<RegistryFriendlyByteBuf, ItemStack> inner)
    {
        this.inner = inner;
    }

    @Override
    public ItemStack decode(final RegistryFriendlyByteBuf buf)
    {
        return CreativeItemGuard.screen(this.inner.decode(buf), buf.registryAccess());
    }

    @Override
    public void encode(final RegistryFriendlyByteBuf buf, final ItemStack stack)
    {
        this.inner.encode(buf, stack);
    }
}
