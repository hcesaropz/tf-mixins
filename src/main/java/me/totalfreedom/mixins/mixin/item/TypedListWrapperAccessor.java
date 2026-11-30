package me.totalfreedom.mixins.mixin.item;

import net.minecraft.nbt.ListTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.level.storage.TagValueInput$TypedListWrapper")
public interface TypedListWrapperAccessor
{
    @Accessor("list")
    ListTag tfm$list();
}
