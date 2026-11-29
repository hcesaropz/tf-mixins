package me.totalfreedom.mixins.mixin.logging;

import com.mojang.serialization.DataResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.storage.TagValueInput$DecodeFromListFailedProblem")
public abstract class DecodeFromListFailedProblemMixin
{
    @Shadow
    public abstract String name();

    @Shadow
    public abstract int index();

    @Shadow
    public abstract DataResult.Error<?> error();

    @Inject(method = "description", at = @At("HEAD"), cancellable = true)
    private void tfm$omitTagPayload(final CallbackInfoReturnable<String> cir)
    {
        cir.setReturnValue(
            "Failed to decode value from field '"
                + this.name()
                + "' at index "
                + this.index()
                + " (tag omitted): "
                + this.error().message()
        );
    }
}
