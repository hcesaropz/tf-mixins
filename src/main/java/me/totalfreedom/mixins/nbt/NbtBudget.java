package me.totalfreedom.mixins.nbt;

import me.totalfreedom.mixins.config.TfMixinsConfig;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtAccounterException;

public final class NbtBudget
{
    public static final long DISK_QUOTA_BYTES = TfMixinsConfig.longValue("disk-quota-bytes");

    public static final int MAX_REGISTRY_SET_ENTRIES = TfMixinsConfig.intValue("max-registry-set-entries");

    public static final int MAX_LIST_ENTRIES = TfMixinsConfig.intValue("max-list-entries");

    public static final int MAX_COMPOUND_ENTRIES = TfMixinsConfig.intValue("max-compound-entries");

    public static final int MAX_DFU_MAP_ENTRIES = TfMixinsConfig.intValue("max-dfu-map-entries");

    public static final int MAX_CONTAINER_NBT_TAGS = TfMixinsConfig.intValue("max-container-nbt-tags");

    public static final long MAX_CONTAINER_ENCODE_NANOS =
        TfMixinsConfig.longValue("max-container-encode-millis") * 1_000_000L;

    public static final int MAX_ITEM_NBT_TAGS = TfMixinsConfig.intValue("max-item-nbt-tags");

    public static final int MAX_ITEM_NESTING_DEPTH = TfMixinsConfig.intValue("max-item-nesting-depth");

    public static final int MAX_NESTED_ITEMS = TfMixinsConfig.intValue("max-nested-items");

    public static final int MAX_NETWORK_COLLECTION = TfMixinsConfig.intValue("max-network-collection");

    public static final int MAX_DISK_DEPTH = TfMixinsConfig.intValue("max-disk-depth");

    public static final int MAX_SNBT_CHARS = TfMixinsConfig.intValue("max-snbt-chars");

    public static final int MAX_SNBT_ELEMENTS = TfMixinsConfig.intValue("max-snbt-elements");

    public static final int MAX_PROBLEM_DESC_CHARS = TfMixinsConfig.intValue("max-problem-desc-chars");

    private NbtBudget()
    {
    }

    public static NbtAccounter diskRead()
    {
        return new NbtAccounter(DISK_QUOTA_BYTES, MAX_DISK_DEPTH);
    }

    public static void checkListEntries(final int count)
    {
        if (count > MAX_LIST_ENTRIES)
        {
            throw new NbtAccounterException(
                "Tried to read NBT list with too many entries: "
                    + count
                    + " where max allowed: "
                    + MAX_LIST_ENTRIES
            );
        }
    }

    public static void checkCompoundEntries(final int size)
    {
        if (size >= MAX_COMPOUND_ENTRIES)
        {
            throw new NbtAccounterException(
                "Tried to read NBT compound with too many entries: "
                    + (size + 1)
                    + " where max allowed: "
                    + MAX_COMPOUND_ENTRIES
            );
        }
    }
}
