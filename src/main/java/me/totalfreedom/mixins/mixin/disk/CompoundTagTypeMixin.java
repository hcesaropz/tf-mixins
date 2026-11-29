package me.totalfreedom.mixins.mixin.disk;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import me.totalfreedom.mixins.nbt.NbtBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.nbt.CompoundTag$1")
public abstract class CompoundTagTypeMixin
{
    @Redirect(
        method = "loadCompound",
        at = @At(
            value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
        )
    )
    private static Object tfm$capCompoundEntries(
        final Object2ObjectOpenHashMap<Object, Object> map,
        final Object key,
        final Object value
    )
    {
        // size() is pre-insert; reject when the next distinct key would exceed the cap.
        if (!map.containsKey(key))
        {
            NbtBudget.checkCompoundEntries(map.size());
        }
        return map.put(key, value);
    }
}
