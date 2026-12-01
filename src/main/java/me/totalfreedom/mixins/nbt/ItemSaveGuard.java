package me.totalfreedom.mixins.nbt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ItemSaveGuard
{
    private static final Logger LOGGER = LoggerFactory.getLogger("tf-mixins");

    private static final int MAX_LISTED = 12;

    private static final int BURST_LINES_PER_SECOND = 20;

    private static final long SKIP_LOG_INTERVAL_MILLIS = 1000L;

    private static final ThreadLocal<Context> CONTEXT = ThreadLocal.withInitial(Context::new);

    private static final Object LOG_LOCK = new Object();
    private static long burstWindowStart;
    private static int burstLines;
    private static volatile long lastSkipLogMillis;

    private static final class Context
    {
        Object current;
        NonNullList<ItemStack> items;
        Object owner;
        final StringBuilder removed = new StringBuilder();
        int removedCount;
        final StringBuilder skipped = new StringBuilder();
        int skippedCount;

        void reset()
        {
            this.items = null;
            this.owner = null;
            this.removed.setLength(0);
            this.removedCount = 0;
            this.skipped.setLength(0);
            this.skippedCount = 0;
        }
    }

    private ItemSaveGuard()
    {
    }

    public static Object enterSaver(final Object saver)
    {
        final Context context = CONTEXT.get();
        final Object previous = context.current;
        context.current = saver;
        return previous;
    }

    public static void exitSaver(final Object previous)
    {
        CONTEXT.get().current = previous;
    }

    static Object currentSaver()
    {
        return CONTEXT.get().current;
    }

    public static void beginContainerSave(final NonNullList<ItemStack> items)
    {
        final Context context = CONTEXT.get();
        context.reset();
        context.items = items;
        context.owner = context.current;
        ContainerNbtGuard.beginSave();
    }

    public static void endContainerSave()
    {
        ContainerNbtGuard.endSave();
        final Context context = CONTEXT.get();
        if (context.removedCount > 0)
        {
            if (allowBurstLine())
            {
                LOGGER.warn(
                    "tf-mixins: removed {} oversized item(s) from {}: {}{}",
                    context.removedCount,
                    describeOwner(context.owner),
                    context.removed,
                    context.skippedCount > 0
                        ? "; also left out of this save: " + context.skipped
                        : ""
                );
            }
        }
        else if (context.skippedCount > 0 && allowSkipLine())
        {
            LOGGER.warn(
                "tf-mixins: left {} item(s) out of this save of {}: {}",
                context.skippedCount,
                describeOwner(context.owner),
                context.skipped
            );
        }
        context.reset();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void containerAdd(final ValueOutput.TypedOutputList output, final Object value)
    {
        if (!(value instanceof ItemStackWithSlot withSlot))
        {
            encodeGuarded(output, value);
            return;
        }
        if (ItemNestingGuard.exceedsSafely(withSlot.stack()))
        {
            refuseContainerItem(withSlot, nestingReason(), true);
            return;
        }
        ContainerNbtGuard.begin();
        try
        {
            output.add(value);
        }
        catch (final RuntimeException ex)
        {
            final ContainerNbtBombException bomb = ContainerNbtGuard.unwrapBomb(ex);
            if (bomb == null)
            {
                throw ex;
            }
            final boolean itemItself = bomb.reason() == ContainerNbtBombException.Reason.ITEM_TAGS;
            if (itemItself)
            {
                ContainerNbtGuard.refundItem();
            }
            refuseContainerItem(withSlot, describe(bomb), itemItself);
        }
        finally
        {
            ContainerNbtGuard.end();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void playerAdd(
        final ValueOutput.TypedOutputList output,
        final Object value,
        final Player player,
        final String inventory
    )
    {
        if (!(value instanceof ItemStackWithSlot withSlot))
        {
            output.add(value);
            return;
        }
        final String reason;
        if (ItemNestingGuard.exceedsSafely(withSlot.stack()))
        {
            reason = nestingReason();
        }
        else
        {
            ContainerNbtGuard.beginItemOnly();
            try
            {
                output.add(value);
                return;
            }
            catch (final RuntimeException ex)
            {
                final ContainerNbtBombException bomb = ContainerNbtGuard.unwrapBomb(ex);
                if (bomb == null)
                {
                    throw ex;
                }
                reason = describe(bomb);
            }
            finally
            {
                ContainerNbtGuard.end();
            }
        }
        if (allowBurstLine())
        {
            LOGGER.warn(
                "tf-mixins: left {} in slot {} out of {}'s {} save ({})",
                itemName(withSlot.stack()),
                withSlot.slot(),
                player == null ? "unknown player" : player.getScoreboardName(),
                inventory,
                reason
            );
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void encodeGuarded(final ValueOutput.TypedOutputList output, final Object value)
    {
        ContainerNbtGuard.begin();
        try
        {
            output.add(value);
        }
        catch (final RuntimeException ex)
        {
            final ContainerNbtBombException bomb = ContainerNbtGuard.unwrapBomb(ex);
            if (bomb == null)
            {
                throw ex;
            }
            final Context context = CONTEXT.get();
            append(context.skipped, context.skippedCount++, "non-item entry (" + describe(bomb) + ")");
        }
        finally
        {
            ContainerNbtGuard.end();
        }
    }

    private static void refuseContainerItem(
        final ItemStackWithSlot withSlot,
        final String reason,
        final boolean removeFromContainer
    )
    {
        final Context context = CONTEXT.get();
        final String entry = "slot " + withSlot.slot() + " " + itemName(withSlot.stack()) + " (" + reason + ")";
        if (removeFromContainer && removeLive(context, withSlot))
        {
            append(context.removed, context.removedCount++, entry);
        }
        else
        {
            append(context.skipped, context.skippedCount++, entry);
        }
    }

    private static boolean removeLive(final Context context, final ItemStackWithSlot withSlot)
    {
        final NonNullList<ItemStack> items = context.items;
        if (items == null || (context.owner instanceof BlockEntity be && be.getLevel() == null))
        {
            return false;
        }
        final int slot = withSlot.slot();
        if (slot < 0 || slot >= items.size() || items.get(slot) != withSlot.stack())
        {
            return false;
        }
        try
        {
            items.set(slot, ItemStack.EMPTY);
            return true;
        }
        catch (final UnsupportedOperationException ex)
        {
            return false;
        }
    }

    private static void append(final StringBuilder out, final int index, final String entry)
    {
        if (index < MAX_LISTED)
        {
            if (index > 0)
            {
                out.append(", ");
            }
            out.append(entry);
        }
        else if (index == MAX_LISTED)
        {
            out.append(", ...");
        }
    }

    static String nestingReason()
    {
        return "nested deeper than " + NbtBudget.MAX_ITEM_NESTING_DEPTH
            + " or more than " + NbtBudget.MAX_NESTED_ITEMS + " nested items";
    }

    static String describe(final ContainerNbtBombException bomb)
    {
        return switch (bomb.reason())
        {
            case ITEM_TAGS -> "over " + NbtBudget.MAX_ITEM_NBT_TAGS + " tags by itself";
            case TOTAL_TAGS -> "container total over " + NbtBudget.MAX_CONTAINER_NBT_TAGS + " tags";
            case DEADLINE -> "container save over "
                + NbtBudget.MAX_CONTAINER_ENCODE_NANOS / 1_000_000L + " ms";
        };
    }

    static String describeOwner(final Object saver)
    {
        if (saver instanceof Entity entity)
        {
            return describeEntity(entity);
        }
        if (!(saver instanceof BlockEntity owner))
        {
            return "an untracked save (no block entity or entity on this thread)";
        }
        final String type = owner.getClass().getSimpleName();
        final BlockPos pos = owner.getBlockPos();
        final String coords = pos.getX() + " " + pos.getY() + " " + pos.getZ();
        final Level level = owner.getLevel();
        if (level == null)
        {
            return "detached " + type + " (no world, e.g. item block-state meta) at " + coords;
        }
        return type + " at " + worldName(level) + " " + coords;
    }

    private static String describeEntity(final Entity entity)
    {
        if (entity instanceof Player player)
        {
            return "player " + player.getScoreboardName();
        }
        final String type = entity.getClass().getSimpleName();
        try
        {
            final BlockPos pos = entity.blockPosition();
            return type + " at " + worldName(entity.level()) + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        }
        catch (final RuntimeException ex)
        {
            return type;
        }
    }

    private static String worldName(final Level level)
    {
        try
        {
            return level.getWorld().getName();
        }
        catch (final RuntimeException ex)
        {
            return level.toString();
        }
    }

    static String itemName(final ItemStack stack)
    {
        try
        {
            return stack.typeHolder().getRegisteredName();
        }
        catch (final RuntimeException ex)
        {
            return "unknown item";
        }
    }

    static boolean allowBurstLine()
    {
        synchronized (LOG_LOCK)
        {
            final long now = System.currentTimeMillis();
            if (now - burstWindowStart >= 1000L)
            {
                burstWindowStart = now;
                burstLines = 0;
            }
            return ++burstLines <= BURST_LINES_PER_SECOND;
        }
    }

    private static boolean allowSkipLine()
    {
        final long now = System.currentTimeMillis();
        if (now - lastSkipLogMillis < SKIP_LOG_INTERVAL_MILLIS)
        {
            return false;
        }
        lastSkipLogMillis = now;
        return true;
    }
}
