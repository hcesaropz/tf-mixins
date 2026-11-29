package me.totalfreedom.mixins.mixin.logging;

import java.util.Map;
import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.StringTagVisitor;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagVisitor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StringTagVisitor.class)
public abstract class StringTagVisitorMixin
{
    @Shadow
    @Final
    private StringBuilder builder;

    @Unique
    private boolean tfm$truncated;

    @Unique
    private boolean tfm$budgetExceeded()
    {
        return this.tfm$truncated || this.builder.length() >= NbtBudget.MAX_SNBT_CHARS;
    }

    @Unique
    private void tfm$markTruncated()
    {
        if (!this.tfm$truncated)
        {
            this.builder.append('…');
            this.tfm$truncated = true;
        }
    }

    @Inject(method = "visitString", at = @At("HEAD"), cancellable = true)
    private void tfm$capVisitString(final StringTag tag, final CallbackInfo ci)
    {
        if (this.tfm$budgetExceeded())
        {
            this.tfm$markTruncated();
            ci.cancel();
            return;
        }

        final String value = tag.value();
        if (value.length() > NbtBudget.MAX_SNBT_CHARS)
        {
            StringTag.quoteAndEscape(value.substring(0, Math.min(64, value.length())), this.builder);
            this.tfm$markTruncated();
            ci.cancel();
        }
    }

    @Inject(method = "visitList", at = @At("HEAD"), cancellable = true)
    private void tfm$capVisitList(final ListTag tag, final CallbackInfo ci)
    {
        ci.cancel();
        if (this.tfm$budgetExceeded())
        {
            this.tfm$markTruncated();
            return;
        }

        this.builder.append('[');
        final int limit = Math.min(tag.size(), NbtBudget.MAX_SNBT_ELEMENTS);
        for (int i = 0; i < limit; i++)
        {
            if (this.tfm$budgetExceeded())
            {
                this.tfm$markTruncated();
                break;
            }
            if (i != 0)
            {
                this.builder.append(',');
            }
            tag.get(i).accept((TagVisitor) (Object) this);
        }
        if (tag.size() > limit)
        {
            this.tfm$markTruncated();
        }
        this.builder.append(']');
    }

    @Inject(method = "visitCompound", at = @At("HEAD"), cancellable = true)
    private void tfm$capVisitCompound(final CompoundTag tag, final CallbackInfo ci)
    {
        ci.cancel();
        if (this.tfm$budgetExceeded())
        {
            this.tfm$markTruncated();
            return;
        }

        this.builder.append('{');
        int emitted = 0;
        for (final Map.Entry<String, Tag> entry : tag.entrySet())
        {
            if (emitted >= NbtBudget.MAX_SNBT_ELEMENTS || this.tfm$budgetExceeded())
            {
                this.tfm$markTruncated();
                break;
            }
            if (emitted != 0)
            {
                this.builder.append(',');
            }
            StringTag.quoteAndEscape(entry.getKey(), this.builder);
            this.builder.append(':');
            entry.getValue().accept((TagVisitor) (Object) this);
            emitted++;
        }
        if (tag.size() > emitted)
        {
            this.tfm$markTruncated();
        }
        this.builder.append('}');
    }
}
