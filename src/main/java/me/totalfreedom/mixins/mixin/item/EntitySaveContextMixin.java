package me.totalfreedom.mixins.mixin.item;

import me.totalfreedom.mixins.nbt.ItemSaveGuard;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
public abstract class EntitySaveContextMixin
{
    @Shadow
    protected abstract void addAdditionalSaveData(ValueOutput output, boolean includeAll);

    @Redirect(
        method = "saveWithoutId(Lnet/minecraft/world/level/storage/ValueOutput;ZZZ)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;addAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueOutput;Z)V"
        )
    )
    private void tfm$trackSavingEntity(final Entity self, final ValueOutput output, final boolean includeAll)
    {
        final Object previous = ItemSaveGuard.enterSaver(self);
        try
        {
            this.addAdditionalSaveData(output, includeAll);
        }
        finally
        {
            ItemSaveGuard.exitSaver(previous);
        }
    }
}
