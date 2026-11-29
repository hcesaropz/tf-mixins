package me.totalfreedom.mixins.config;

import java.util.List;
import java.util.Set;
import me.totalfreedom.mixins.config.TfMixinsConfig.Feature;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class TfMixinsPlugin implements IMixinConfigPlugin
{
    private String root = "";

    @Override
    public void onLoad(final String mixinPackage)
    {
        this.root = mixinPackage + ".";
        TfMixinsConfig.init();
    }

    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName)
    {
        final Feature feature = featureOf(
            mixinClassName.startsWith(this.root) ? mixinClassName.substring(this.root.length()) : mixinClassName
        );
        return feature == null || TfMixinsConfig.isEnabled(feature);
    }

    /** The feature a mixin belongs to ({@code "disk.NbtIoMixin"} etc.), or {@code null} for core. */
    static Feature featureOf(final String mixin)
    {
        final int dot = mixin.indexOf('.');
        final String group = dot < 0 ? "" : mixin.substring(0, dot);
        final String name = mixin.substring(dot + 1);
        return switch (group)
        {
            case "disk" -> Feature.DISK_LIMITS;
            case "codec" -> Feature.DECODE_LIMITS;
            case "logging" -> Feature.LOG_LIMITS;
            case "fix" -> name.equals("BlockEntityOwnerMixin") ? Feature.LIVE_INVENTORY_HOLDER : null;
            case "network" -> switch (name)
            {
                case "ItemStackCreativeCodecMixin", "CreativeSlotGuardMixin" -> Feature.CREATIVE_GUARD;
                default -> Feature.NETWORK_LIMITS;
            };
            case "item" -> switch (name)
            {
                case "InventoryMixin", "PlayerEnderChestContainerMixin" -> Feature.PLAYER_GUARD;
                case "TagValueOutputMixin", "TagValueOutputListMixin" -> Feature.ENTITY_SAVE_GUARD;
                default -> null;
            };
            default -> null;
        };
    }

    @Override
    public String getRefMapperConfig()
    {
        return null;
    }

    @Override
    public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets)
    {
    }

    @Override
    public List<String> getMixins()
    {
        return null;
    }

    @Override
    public void preApply(
        final String targetClassName,
        final ClassNode targetClass,
        final String mixinClassName,
        final IMixinInfo mixinInfo
    )
    {
    }

    @Override
    public void postApply(
        final String targetClassName,
        final ClassNode targetClass,
        final String mixinClassName,
        final IMixinInfo mixinInfo
    )
    {
    }
}
