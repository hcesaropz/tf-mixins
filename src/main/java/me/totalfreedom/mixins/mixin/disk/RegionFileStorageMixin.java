package me.totalfreedom.mixins.mixin.disk;

import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RegionFileStorage.class)
public abstract class RegionFileStorageMixin
{
    @Redirect(
        method = "scanChunk(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/nbt/StreamTagVisitor;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/nbt/NbtAccounter;unlimitedHeap()Lnet/minecraft/nbt/NbtAccounter;"
        )
    )
    private static NbtAccounter tfm$boundedRegionScan()
    {
        return NbtBudget.diskRead();
    }
}
