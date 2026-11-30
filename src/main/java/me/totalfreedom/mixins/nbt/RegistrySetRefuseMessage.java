package me.totalfreedom.mixins.nbt;

import java.util.function.Supplier;

public final class RegistrySetRefuseMessage implements Supplier<String>
{
    private final String action;
    private final int size;

    public RegistrySetRefuseMessage(final String action, final int size)
    {
        this.action = action;
        this.size = size;
    }

    @Override
    public String get()
    {
        return "tf-mixins: refusing to "
            + this.action
            + " registry-set with "
            + this.size
            + " entries (max "
            + NbtBudget.MAX_REGISTRY_SET_ENTRIES
            + ")";
    }
}
