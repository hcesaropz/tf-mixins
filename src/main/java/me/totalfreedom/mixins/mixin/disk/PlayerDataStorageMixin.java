package me.totalfreedom.mixins.mixin.disk;

import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PlayerDataStorage.class)
public abstract class PlayerDataStorageMixin
{
    @Redirect(
        method = "load(Lnet/minecraft/server/players/NameAndId;Ljava/lang/String;)Ljava/util/Optional;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/nbt/NbtAccounter;unlimitedHeap()Lnet/minecraft/nbt/NbtAccounter;"
        )
    )
    private static NbtAccounter tfm$boundedPlayerDatRead()
    {
        return NbtBudget.diskRead();
    }
}
