package me.totalfreedom.mixins.nbt;

import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ContainerNbtGuard
{
    private static final Logger LOGGER = LoggerFactory.getLogger("tf-mixins");

    private static final long LOG_THROTTLE_MILLIS = 1000L;

    private static final AtomicInteger ACTIVE_SCOPES = new AtomicInteger();

    private static final ThreadLocal<long[]> STATE = ThreadLocal.withInitial(() -> new long[7]);

    private static volatile long lastLoadLogMillis;

    private ContainerNbtGuard()
    {
    }

    public static void beginSave()
    {
        final long[] state = STATE.get();
        state[4] = 1L;
        state[1] = 0L;
        state[2] = System.nanoTime() + NbtBudget.MAX_CONTAINER_ENCODE_NANOS;
        state[3] = 0L;
    }

    public static void endSave()
    {
        STATE.get()[4] = 0L;
    }

    public static void begin()
    {
        open(false);
    }

    public static void beginItemOnly()
    {
        open(true);
    }

    private static void open(final boolean itemOnly)
    {
        final long[] state = STATE.get();
        if (state[0] == 0L)
        {
            if (state[4] == 0L)
            {
                state[1] = 0L;
                state[2] = System.nanoTime() + NbtBudget.MAX_CONTAINER_ENCODE_NANOS;
                state[3] = 0L;
            }
            ACTIVE_SCOPES.incrementAndGet();
        }
        state[0] = 1L;
        state[5] = 0L;
        state[6] = itemOnly ? 1L : 0L;
    }

    public static void end()
    {
        final long[] state = STATE.get();
        if (state[0] != 0L)
        {
            state[0] = 0L;
            ACTIVE_SCOPES.decrementAndGet();
        }
    }

    public static void refundItem()
    {
        final long[] state = STATE.get();
        state[1] = Math.max(0L, state[1] - state[5]);
    }

    public static boolean isActive()
    {
        if (ACTIVE_SCOPES.get() == 0)
        {
            return false;
        }
        return STATE.get()[0] != 0L;
    }

    public static void countTag()
    {
        addWork(1L);
    }

    public static void countBulk(final int entries)
    {
        addWork(entries);
    }

    @SuppressWarnings("checkstyle:MagicNumber")
    private static void addWork(final long units)
    {
        if (ACTIVE_SCOPES.get() == 0)
        {
            return;
        }
        final long[] state = STATE.get();
        if (state[0] == 0L)
        {
            return;
        }
        final long own = state[5] + units;
        state[5] = own;
        final long count = state[1] + units;
        state[1] = count;
        if (own > NbtBudget.MAX_ITEM_NBT_TAGS)
        {
            throw new ContainerNbtBombException(ContainerNbtBombException.Reason.ITEM_TAGS, own);
        }
        if (state[6] != 0L)
        {
            return;
        }
        if (count > NbtBudget.MAX_CONTAINER_NBT_TAGS)
        {
            throw new ContainerNbtBombException(ContainerNbtBombException.Reason.TOTAL_TAGS, count);
        }
        final long calls = state[3] + 1L;
        state[3] = calls;
        if ((calls & 0x3FL) == 0L && System.nanoTime() > state[2])
        {
            throw new ContainerNbtBombException(ContainerNbtBombException.Reason.DEADLINE, count);
        }
    }

    public static ContainerNbtBombException unwrapBomb(final Throwable thrown)
    {
        Throwable current = thrown;
        while (current != null)
        {
            if (current instanceof ContainerNbtBombException bomb)
            {
                return bomb;
            }
            current = current.getCause();
        }
        return null;
    }

    public static void noteLoadRefused()
    {
        final long now = System.currentTimeMillis();
        if (now - lastLoadLogMillis < LOG_THROTTLE_MILLIS)
        {
            return;
        }
        lastLoadLogMillis = now;
        LOGGER.warn(
            "tf-mixins: refusing to load container; raw item NBT over tag budget {} or compound wider than {}",
            NbtBudget.MAX_CONTAINER_NBT_TAGS,
            NbtBudget.MAX_DFU_MAP_ENTRIES
        );
    }
}
