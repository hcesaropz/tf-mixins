package me.totalfreedom.mixins.nbt;

import java.util.function.Supplier;

public final class CompoundMapRefuseMessage implements Supplier<String>
{
    private final int size;

    public CompoundMapRefuseMessage(final int size)
    {
        this.size = size;
    }

    @Override
    public String get()
    {
        return "tf-mixins: refusing to decode map/compound with "
            + this.size
            + " entries (max "
            + NbtBudget.MAX_DFU_MAP_ENTRIES
            + ")";
    }
}
