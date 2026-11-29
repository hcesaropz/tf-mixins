package me.totalfreedom.mixins.mixin.disk;

import java.io.DataInput;
import java.nio.file.Path;
import me.totalfreedom.mixins.nbt.NbtBudget;
import me.totalfreedom.mixins.nbt.NbtSizeGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NbtIo.class)
public abstract class NbtIoMixin
{
    @Redirect(
        method = "read(Ljava/nio/file/Path;)Lnet/minecraft/nbt/CompoundTag;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/nbt/NbtAccounter;unlimitedHeap()Lnet/minecraft/nbt/NbtAccounter;"
        )
    )
    private static NbtAccounter tfm$boundedDiskReadFromPath()
    {
        return NbtBudget.diskRead();
    }

    @Redirect(
        method = "read(Ljava/io/DataInput;)Lnet/minecraft/nbt/CompoundTag;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/nbt/NbtAccounter;unlimitedHeap()Lnet/minecraft/nbt/NbtAccounter;"
        )
    )
    private static NbtAccounter tfm$boundedDiskReadFromDataInput()
    {
        return NbtBudget.diskRead();
    }

    @Inject(
        method = "writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V",
        at = @At("HEAD")
    )
    private static void tfm$guardWriteCompressedToPath(final CompoundTag tag, final Path file, final CallbackInfo ci)
    {
        NbtSizeGuard.checkWritable(tag, file);
    }

    @Inject(
        method = "write(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V",
        at = @At("HEAD")
    )
    private static void tfm$guardWriteToPath(final CompoundTag tag, final Path file, final CallbackInfo ci)
    {
        NbtSizeGuard.checkWritable(tag, file);
    }
}
