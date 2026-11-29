package me.totalfreedom.mixins.mixin.disk;

import me.totalfreedom.mixins.nbt.NbtBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.minecraft.nbt.ListTag$1")
public abstract class ListTagTypeMixin
{
    // loadList locals: 0=input, 1=accounter, 2=typeId, 3=count
    @ModifyVariable(
        method = "loadList",
        at = @At("STORE"),
        index = 3
    )
    private static int tfm$capLoadListCount(final int count)
    {
        NbtBudget.checkListEntries(count);
        return count;
    }

    // parseList locals: 0=input, 1=visitor, 2=accounter, 3=elementType, 4=count
    @ModifyVariable(
        method = "parseList",
        at = @At("STORE"),
        index = 4
    )
    private static int tfm$capParseListCount(final int count)
    {
        NbtBudget.checkListEntries(count);
        return count;
    }
}
