package me.totalfreedom.mixins.mixin.logging;

import me.totalfreedom.mixins.nbt.NbtBudget;
import net.minecraft.util.ProblemReporter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.minecraft.util.ProblemReporter$Collector")
public abstract class ProblemReporterCollectorMixin
{
    @ModifyVariable(
        method = "report",
        at = @At("HEAD"),
        argsOnly = true
    )
    private ProblemReporter.Problem tfm$truncateProblemDescription(final ProblemReporter.Problem problem)
    {
        return () ->
        {
            final String description = problem.description();
            if (description == null)
            {
                return "";
            }
            if (description.length() <= NbtBudget.MAX_PROBLEM_DESC_CHARS)
            {
                return description;
            }
            return description.substring(0, NbtBudget.MAX_PROBLEM_DESC_CHARS)
                + "… [truncated, "
                + description.length()
                + " chars]";
        };
    }
}
