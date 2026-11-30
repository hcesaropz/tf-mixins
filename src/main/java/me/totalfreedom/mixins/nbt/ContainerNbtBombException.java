package me.totalfreedom.mixins.nbt;

public final class ContainerNbtBombException extends RuntimeException
{
    public enum Reason
    {
        ITEM_TAGS,
        TOTAL_TAGS,
        DEADLINE
    }

    private final Reason reason;
    private final long count;

    public ContainerNbtBombException(final Reason reason, final long count)
    {
        super("item encode budget exceeded: " + reason, null, false, false);
        this.reason = reason;
        this.count = count;
    }

    public Reason reason()
    {
        return this.reason;
    }

    public long count()
    {
        return this.count;
    }
}
