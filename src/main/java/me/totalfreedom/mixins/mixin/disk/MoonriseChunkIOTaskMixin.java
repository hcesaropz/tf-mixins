package me.totalfreedom.mixins.mixin.disk;

import net.minecraft.nbt.NbtAccounterException;
import net.minecraft.nbt.NbtException;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "ca.spottedleaf.moonrise.patches.chunk_system.io.MoonriseRegionFileIO$ChunkIOTask")
public abstract class MoonriseChunkIOTaskMixin
{
    @Redirect(
        method = {
            "performReadIO",
            "performReadDecompress"
        },
        at = @At(
            value = "INVOKE",
            target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Throwable;)V"
        )
    )
    private void tfm$shortNbtFailureLog(final Logger logger, final String message, final Throwable throwable)
    {
        if (isNbtBudgetFailure(throwable))
        {
            logger.error("{}: {}", message, rootMessage(throwable));
            return;
        }
        logger.error(message, throwable);
    }

    private static boolean isNbtBudgetFailure(final Throwable throwable)
    {
        for (Throwable t = throwable; t != null; t = t.getCause())
        {
            if (t instanceof NbtAccounterException || t instanceof NbtException)
            {
                return true;
            }
        }
        return false;
    }

    private static String rootMessage(final Throwable throwable)
    {
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root)
        {
            root = root.getCause();
        }
        final String msg = root.getMessage();
        return root.getClass().getSimpleName() + (msg == null || msg.isEmpty() ? "" : ": " + msg);
    }
}
