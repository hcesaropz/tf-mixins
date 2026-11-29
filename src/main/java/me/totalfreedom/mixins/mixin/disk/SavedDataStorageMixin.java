package me.totalfreedom.mixins.mixin.disk;

import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SavedDataStorage.class)
public abstract class SavedDataStorageMixin
{
    @Redirect(
        method = "readTagFromDisk(Ljava/nio/file/Path;Lnet/minecraft/util/datafix/DataFixTypes;I)Lnet/minecraft/nbt/CompoundTag;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/nbt/NbtAccounter;unlimitedHeap()Lnet/minecraft/nbt/NbtAccounter;"
        )
    )
    private static NbtAccounter tfm$boundedSavedDataRead()
    {
        return NbtBudget.diskRead();
    }
}
