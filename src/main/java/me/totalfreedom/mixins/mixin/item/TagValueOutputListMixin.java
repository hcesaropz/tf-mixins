package me.totalfreedom.mixins.mixin.item;

import me.totalfreedom.mixins.nbt.OutputItemGuard;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.storage.TagValueOutput$TypedListWrapper")
public abstract class TagValueOutputListMixin
{
    @Shadow
    @Final
    private String name;

    @Inject(method = "add(Ljava/lang/Object;)V", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("rawtypes")
    private void tfm$guardListedItem(final Object value, final CallbackInfo ci)
    {
        if (OutputItemGuard.add((ValueOutput.TypedOutputList) (Object) this, this.name, value))
        {
            ci.cancel();
        }
    }
}
