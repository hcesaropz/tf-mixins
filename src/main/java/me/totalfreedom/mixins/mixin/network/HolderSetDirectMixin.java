package me.totalfreedom.mixins.mixin.network;

import java.util.List;
import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.nbt.NbtAccounterException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.core.HolderSet$Direct")
public abstract class HolderSetDirectMixin
{
    @Inject(method = "<init>(Ljava/util/List;)V", at = @At("HEAD"))
    private static void tfm$capDirectHolderSet(final List<?> contents, final CallbackInfo ci)
    {
        final int size = contents.size();
        if (size > NbtBudget.MAX_REGISTRY_SET_ENTRIES)
        {
            throw new NbtAccounterException(
                "tf-mixins: refusing to create Direct HolderSet with "
                    + size
                    + " entries (max "
                    + NbtBudget.MAX_REGISTRY_SET_ENTRIES
                    + ")"
            );
        }
    }
}
