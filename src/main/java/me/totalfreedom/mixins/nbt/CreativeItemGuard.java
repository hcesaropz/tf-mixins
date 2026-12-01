package me.totalfreedom.mixins.nbt;

import com.mojang.serialization.DynamicOps;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CreativeItemGuard
{
    private static final Logger LOGGER = LoggerFactory.getLogger("tf-mixins");

    private static final int LINES_PER_SECOND = 10;

    private static final Map<ItemStack, String> REFUSED = Collections.synchronizedMap(new WeakHashMap<>());

    private static final Object LOG_LOCK = new Object();
    private static long windowStart;
    private static int lines;
    private static int suppressed;

    private CreativeItemGuard()
    {
    }

    public static ItemStack screen(final ItemStack stack, final RegistryAccess registries)
    {
        if (stack.isEmpty() || ContainerNbtGuard.isActive())
        {
            return stack;
        }
        final String reason = check(stack, registries);
        if (reason == null)
        {
            return stack;
        }
        final ItemStack marker = new ItemStack(Items.AIR, 0);
        REFUSED.put(marker, ItemSaveGuard.itemName(stack) + " (" + reason + ")");
        return marker;
    }

    private static String check(final ItemStack stack, final RegistryAccess registries)
    {
        if (ItemNestingGuard.exceedsSafely(stack))
        {
            return ItemSaveGuard.nestingReason();
        }
        final DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ContainerNbtGuard.beginItemOnly();
        try
        {
            ItemStack.CODEC.encodeStart(ops, stack);
            return null;
        }
        catch (final RuntimeException ex)
        {
            final ContainerNbtBombException bomb = ContainerNbtGuard.unwrapBomb(ex);
            return bomb == null ? null : ItemSaveGuard.describe(bomb);
        }
        finally
        {
            ContainerNbtGuard.end();
        }
    }

    public static ItemStack resolve(final ItemStack stack, final ServerPlayer player, final int slot)
    {
        if (stack == ItemStack.EMPTY || !stack.isEmpty())
        {
            return stack;
        }
        final String refused = REFUSED.remove(stack);
        if (refused == null)
        {
            return stack;
        }
        final int skippedBefore = allowLine();
        if (skippedBefore >= 0)
        {
            LOGGER.warn(
                "tf-mixins: refused a creative-inventory item from {} for {}: {}{}",
                player == null ? "unknown player" : player.getScoreboardName(),
                slot < 0 ? "a drop" : "slot " + slot,
                refused,
                skippedBefore > 0 ? " (" + skippedBefore + " similar line(s) suppressed)" : ""
            );
        }
        return ItemStack.EMPTY;
    }

    private static int allowLine()
    {
        synchronized (LOG_LOCK)
        {
            final long now = System.currentTimeMillis();
            if (now - windowStart >= 1000L)
            {
                windowStart = now;
                lines = 0;
            }
            if (++lines > LINES_PER_SECOND)
            {
                suppressed++;
                return -1;
            }
            final int count = suppressed;
            suppressed = 0;
            return count;
        }
    }
}
