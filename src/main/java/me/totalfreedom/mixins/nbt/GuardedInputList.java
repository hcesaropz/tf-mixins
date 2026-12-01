package me.totalfreedom.mixins.nbt;

import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.level.storage.ValueInput;

public final class GuardedInputList<T> implements ValueInput.TypedInputList<T>
{
    private final List<T> items;

    public GuardedInputList(final List<T> items)
    {
        this.items = items;
    }

    @Override
    public boolean isEmpty()
    {
        return this.items.isEmpty();
    }

    @Override
    public Stream<T> stream()
    {
        return this.items.stream();
    }

    @Override
    public Iterator<T> iterator()
    {
        return this.items.iterator();
    }
}
