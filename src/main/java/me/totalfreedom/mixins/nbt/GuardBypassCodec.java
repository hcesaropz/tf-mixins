package me.totalfreedom.mixins.nbt;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;

public final class GuardBypassCodec<A> implements Codec<A>
{
    private final Codec<A> raw;
    private final Codec<A> cached;

    public GuardBypassCodec(final Codec<A> raw, final Codec<A> cached)
    {
        this.raw = raw;
        this.cached = cached;
    }

    @Override
    public <T> DataResult<T> encode(final A input, final DynamicOps<T> ops, final T prefix)
    {
        if (ContainerNbtGuard.isActive())
        {
            return this.raw.encodeStart(ops, input);
        }
        return this.cached.encode(input, ops, prefix);
    }

    @Override
    public <T> DataResult<Pair<A, T>> decode(final DynamicOps<T> ops, final T input)
    {
        return this.cached.decode(ops, input);
    }

    @Override
    public String toString()
    {
        return this.cached.toString();
    }
}
