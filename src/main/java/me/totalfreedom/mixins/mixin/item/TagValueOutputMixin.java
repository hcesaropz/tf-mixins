package me.totalfreedom.mixins.mixin.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import me.totalfreedom.mixins.nbt.OutputItemGuard;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TagValueOutput.class)
public abstract class TagValueOutputMixin
{
    @Shadow
    @Final
    private DynamicOps<Tag> ops;

    @Inject(
        method = "store(Ljava/lang/String;Lcom/mojang/serialization/Codec;Ljava/lang/Object;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    @SuppressWarnings("rawtypes")
    private void tfm$guardStoredItem(final String key, final Codec codec, final Object value, final CallbackInfo ci)
    {
        if (OutputItemGuard.store((ValueOutput) (Object) this, this.ops, key, codec, value))
        {
            ci.cancel();
        }
    }
}
