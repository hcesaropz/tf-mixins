package me.totalfreedom.mixins.mixin.network;

import me.totalfreedom.mixins.nbt.CreativeItemGuard;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreativeSlotGuardMixin
{
    @Shadow
    public ServerPlayer player;

    @Redirect(
        method = "handleSetCreativeModeSlot(Lnet/minecraft/network/protocol/game/ServerboundSetCreativeModeSlotPacket;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundSetCreativeModeSlotPacket;itemStack()Lnet/minecraft/world/item/ItemStack;"
        )
    )
    private ItemStack tfm$dropRefusedCreativeItem(final ServerboundSetCreativeModeSlotPacket packet)
    {
        return CreativeItemGuard.resolve(packet.itemStack(), this.player, packet.slotNum());
    }
}
