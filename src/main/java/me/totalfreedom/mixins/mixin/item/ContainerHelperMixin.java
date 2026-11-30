package me.totalfreedom.mixins.mixin.item;

import com.mojang.serialization.Codec;
import java.util.List;
import me.totalfreedom.mixins.nbt.ContainerNbtGuard;
import me.totalfreedom.mixins.nbt.GuardedInputList;
import me.totalfreedom.mixins.nbt.ItemSaveGuard;
import me.totalfreedom.mixins.nbt.NbtBudget;
import me.totalfreedom.mixins.nbt.NbtSizeGuard;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ContainerHelper.class)
public abstract class ContainerHelperMixin
{
    @Redirect(
        method = "loadAllItems",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/ValueInput;listOrEmpty(Ljava/lang/String;Lcom/mojang/serialization/Codec;)Lnet/minecraft/world/level/storage/ValueInput$TypedInputList;"
        )
    )
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static ValueInput.TypedInputList tfm$guardItemDecode(
        final ValueInput input,
        final String name,
        final Codec codec
    )
    {
        final ValueInput.TypedInputList raw = input.listOrEmpty(name, codec);
        if (raw instanceof TypedListWrapperAccessor wrapper)
        {
            final ListTag list = wrapper.tfm$list();
            if (list != null
                && (NbtSizeGuard.exceedsTagBudget(list, NbtBudget.MAX_CONTAINER_NBT_TAGS)
                    || NbtSizeGuard.hasOversizedCompound(list, NbtBudget.MAX_DFU_MAP_ENTRIES)))
            {
                ContainerNbtGuard.noteLoadRefused();
                return new GuardedInputList(List.of());
            }
        }
        return raw;
    }

    @Inject(
        method = "saveAllItems(Lnet/minecraft/world/level/storage/ValueOutput;Lnet/minecraft/core/NonNullList;Z)V",
        at = @At("HEAD")
    )
    private static void tfm$beginSaveSession(
        final ValueOutput output,
        final NonNullList<ItemStack> items,
        final boolean saveEmpty,
        final CallbackInfo ci
    )
    {
        ItemSaveGuard.beginContainerSave(items);
    }

    @Inject(
        method = "saveAllItems(Lnet/minecraft/world/level/storage/ValueOutput;Lnet/minecraft/core/NonNullList;Z)V",
        at = @At("RETURN")
    )
    private static void tfm$endSaveSession(final CallbackInfo ci)
    {
        ItemSaveGuard.endContainerSave();
    }

    @Redirect(
        method = "saveAllItems(Lnet/minecraft/world/level/storage/ValueOutput;Lnet/minecraft/core/NonNullList;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/ValueOutput$TypedOutputList;add(Ljava/lang/Object;)V"
        )
    )
    @SuppressWarnings("rawtypes")
    private static void tfm$guardItemEncode(final ValueOutput.TypedOutputList itemsOutput, final Object value)
    {
        ItemSaveGuard.containerAdd(itemsOutput, value);
    }
}
