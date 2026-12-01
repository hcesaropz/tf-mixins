package me.totalfreedom.mixins.nbt;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.UseRemainder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ItemNestingGuard
{
    private static final Logger LOGGER = LoggerFactory.getLogger("tf-mixins");

    private static volatile boolean disabled;

    private ItemNestingGuard()
    {
    }

    public static boolean exceedsSafely(final ItemStack stack)
    {
        if (disabled)
        {
            return false;
        }
        try
        {
            return exceeds(stack);
        }
        catch (final LinkageError error)
        {
            disabled = true;
            LOGGER.error("tf-mixins: item nesting pre-scan disabled; item component API mismatch", error);
            return false;
        }
    }

    public static boolean exceeds(final ItemStack stack)
    {
        if (stack == null || stack.isEmpty())
        {
            return false;
        }
        return walk(stack, 0, NbtBudget.MAX_NESTED_ITEMS) < 0;
    }

    private static int walk(final DataComponentGetter item, final int depth, final int budget)
    {
        int remaining = budget;

        final ItemContainerContents container = item.get(DataComponents.CONTAINER);
        if (container != null)
        {
            for (final ItemStackTemplate child : container.nonEmptyItems())
            {
                remaining = child(child, depth, remaining);
                if (remaining < 0)
                {
                    return -1;
                }
            }
        }

        final BundleContents bundle = item.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null)
        {
            for (final ItemStackTemplate child : bundle.items())
            {
                remaining = child(child, depth, remaining);
                if (remaining < 0)
                {
                    return -1;
                }
            }
        }

        final ChargedProjectiles projectiles = item.get(DataComponents.CHARGED_PROJECTILES);
        if (projectiles != null)
        {
            for (final ItemStackTemplate child : projectiles.items())
            {
                remaining = child(child, depth, remaining);
                if (remaining < 0)
                {
                    return -1;
                }
            }
        }

        final UseRemainder remainder = item.get(DataComponents.USE_REMAINDER);
        if (remainder != null)
        {
            remaining = child(remainder.convertInto(), depth, remaining);
        }

        return remaining;
    }

    private static int child(final ItemStackTemplate child, final int parentDepth, final int budget)
    {
        if (child == null)
        {
            return budget;
        }
        final int depth = parentDepth + 1;
        if (budget <= 0 || depth > NbtBudget.MAX_ITEM_NESTING_DEPTH)
        {
            return -1;
        }
        return walk(child, depth, budget - 1);
    }
}
