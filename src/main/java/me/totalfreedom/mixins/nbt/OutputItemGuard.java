package me.totalfreedom.mixins.nbt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OutputItemGuard
{
    private static final Logger LOGGER = LoggerFactory.getLogger("tf-mixins");

    private static final ThreadLocal<boolean[]> BYPASS = ThreadLocal.withInitial(() -> new boolean[1]);

    private OutputItemGuard()
    {
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static boolean store(
        final ValueOutput output,
        final DynamicOps<Tag> ops,
        final String key,
        final Codec codec,
        final Object value
    )
    {
        if (value instanceof ItemStack stack)
        {
            if (stack.isEmpty() || passThrough())
            {
                return false;
            }
            final String reason = ItemNestingGuard.exceedsSafely(stack)
                ? ItemSaveGuard.nestingReason()
                : storeGuarded(output, key, codec, stack);
            if (reason != null)
            {
                note(ItemSaveGuard.itemName(stack), "'" + key + "'", reason);
            }
            return true;
        }
        if (value instanceof EntityEquipment equipment)
        {
            if (passThrough())
            {
                return false;
            }
            storeEquipment(output, ops, key, codec, equipment);
            return true;
        }
        if (value instanceof MerchantOffers || value instanceof PotDecorations)
        {
            if (passThrough())
            {
                return false;
            }
            final String reason = storeGuarded(output, key, codec, value);
            if (reason != null)
            {
                note(value instanceof MerchantOffers ? "all trades" : "pot sherds", "'" + key + "'", reason);
            }
            return true;
        }
        return false;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static boolean add(final ValueOutput.TypedOutputList output, final String listName, final Object value)
    {
        final ItemStack stack;
        final String where;
        if (value instanceof ItemStack plain)
        {
            stack = plain;
            where = "'" + listName + "' list";
        }
        else if (value instanceof ItemStackWithSlot withSlot)
        {
            stack = withSlot.stack();
            where = "'" + listName + "' slot " + withSlot.slot();
        }
        else
        {
            return false;
        }
        if (stack.isEmpty() || passThrough())
        {
            return false;
        }
        final String reason;
        if (ItemNestingGuard.exceedsSafely(stack))
        {
            reason = ItemSaveGuard.nestingReason();
        }
        else
        {
            ContainerNbtGuard.beginItemOnly();
            try
            {
                output.add(value);
                return true;
            }
            catch (final RuntimeException ex)
            {
                final ContainerNbtBombException bomb = ContainerNbtGuard.unwrapBomb(ex);
                if (bomb == null)
                {
                    throw ex;
                }
                reason = ItemSaveGuard.describe(bomb);
            }
            finally
            {
                ContainerNbtGuard.end();
            }
        }
        note(ItemSaveGuard.itemName(stack), where, reason);
        return true;
    }

    private static boolean passThrough()
    {
        return ContainerNbtGuard.isActive() || BYPASS.get()[0];
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static String storeGuarded(final ValueOutput output, final String key, final Codec codec, final Object value)
    {
        ContainerNbtGuard.beginItemOnly();
        try
        {
            output.store(key, codec, value);
            return null;
        }
        catch (final RuntimeException ex)
        {
            final ContainerNbtBombException bomb = ContainerNbtGuard.unwrapBomb(ex);
            if (bomb == null)
            {
                throw ex;
            }
            return ItemSaveGuard.describe(bomb);
        }
        finally
        {
            ContainerNbtGuard.end();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void storeEquipment(
        final ValueOutput output,
        final DynamicOps<Tag> ops,
        final String key,
        final Codec codec,
        final EntityEquipment equipment
    )
    {
        boolean nested = false;
        for (final EquipmentSlot slot : EquipmentSlot.VALUES)
        {
            final ItemStack stack = equipment.get(slot);
            if (!stack.isEmpty() && ItemNestingGuard.exceedsSafely(stack))
            {
                nested = true;
                break;
            }
        }
        if (!nested && storeGuarded(output, key, codec, equipment) == null)
        {
            return;
        }
        final EntityEquipment kept = new EntityEquipment();
        for (final EquipmentSlot slot : EquipmentSlot.VALUES)
        {
            final ItemStack stack = equipment.get(slot);
            if (stack.isEmpty())
            {
                continue;
            }
            final String reason = ItemNestingGuard.exceedsSafely(stack)
                ? ItemSaveGuard.nestingReason()
                : trialEncode(ops, stack);
            if (reason == null)
            {
                kept.set(slot, stack);
            }
            else
            {
                note(ItemSaveGuard.itemName(stack), "'" + key + "' " + slot.getSerializedName(), reason);
            }
        }
        if (kept.isEmpty())
        {
            return;
        }
        final boolean[] bypass = BYPASS.get();
        bypass[0] = true;
        try
        {
            output.store(key, codec, kept);
        }
        finally
        {
            bypass[0] = false;
        }
    }

    private static String trialEncode(final DynamicOps<Tag> ops, final ItemStack stack)
    {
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

    private static void note(final String item, final String where, final String reason)
    {
        if (ItemSaveGuard.allowBurstLine())
        {
            LOGGER.warn(
                "tf-mixins: left {} ({}) out of the save of {} ({})",
                item,
                where,
                ItemSaveGuard.describeOwner(ItemSaveGuard.currentSaver()),
                reason
            );
        }
    }
}
