package me.totalfreedom.mixins.nbt;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounterException;
import net.minecraft.nbt.Tag;

public final class NbtSizeGuard
{
    public static final long MAX_TAGS = me.totalfreedom.mixins.config.TfMixinsConfig.longValue("max-tags");

    private NbtSizeGuard()
    {
    }

    public static boolean exceedsTagBudget(final Tag root, final long maxTags)
    {
        long tags = 0L;

        final Deque<Tag> stack = new ArrayDeque<>();
        stack.push(root);

        while (!stack.isEmpty())
        {
            final Tag current = stack.pop();

            if (++tags > maxTags)
            {
                return true;
            }

            if (current instanceof CompoundTag compound)
            {
                for (final Tag child : compound.values())
                {
                    stack.push(child);
                }
            }
            else if (current instanceof CollectionTag collection)
            {
                for (final Tag child : collection)
                {
                    stack.push(child);
                }
            }
        }

        return false;
    }

    public static boolean hasOversizedCompound(final Tag root, final int maxKeys)
    {
        final Deque<Tag> stack = new ArrayDeque<>();
        stack.push(root);

        while (!stack.isEmpty())
        {
            final Tag current = stack.pop();

            if (current instanceof CompoundTag compound)
            {
                if (compound.size() > maxKeys)
                {
                    return true;
                }
                for (final Tag child : compound.values())
                {
                    stack.push(child);
                }
            }
            else if (current instanceof CollectionTag collection)
            {
                for (final Tag child : collection)
                {
                    stack.push(child);
                }
            }
        }

        return false;
    }

    public static void checkWritable(final CompoundTag tag, final Path target)
    {
        final long quota = NbtBudget.DISK_QUOTA_BYTES;

        long bytes = 0L;
        long tags = 0L;

        final Deque<Tag> stack = new ArrayDeque<>();
        stack.push(tag);

        while (!stack.isEmpty())
        {
            final Tag current = stack.pop();

            if (++tags > MAX_TAGS)
            {
                throw reject(target, "tag count", tags, MAX_TAGS);
            }

            if (current instanceof CompoundTag compound)
            {
                // 48-byte base + ~64 bytes per entry (key overhead), children pushed below.
                bytes += 48L + (long) compound.size() * 64L;
                for (final Tag child : compound.values())
                {
                    stack.push(child);
                }
            }
            else if (current instanceof CollectionTag collection)
            {
                bytes += 37L + (long) collection.size() * 4L;
                for (final Tag child : collection)
                {
                    stack.push(child);
                }
            }
            else
            {
                final int leaf = current.sizeInBytes();
                bytes += leaf < 0 ? Integer.MAX_VALUE : leaf;
            }

            if (bytes > quota)
            {
                throw reject(target, "size", bytes, quota);
            }
        }
    }

    private static NbtAccounterException reject(final Path target, final String kind, final long actual, final long limit)
    {
        return new NbtAccounterException(
            "Refusing to write NBT to "
                + target.getFileName()
                + "; "
                + kind
                + " reached at least "
                + actual
                + " which exceeds the allowed "
                + limit
        );
    }
}
