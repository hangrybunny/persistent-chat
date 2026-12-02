package dev.liqw.persistentchat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.liqw.persistentchat.PersistentChat;
import dev.liqw.persistentchat.utils.LiveChatMode;
import dev.liqw.persistentchat.utils.PublicChatText;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerChatMixin {
    @Shadow public ServerPlayer player;

    @WrapOperation(method = "broadcastChatMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V"))
    private void recordGlobalChat(PlayerList list, PlayerChatMessage message, ServerPlayer sender, ChatType.Bound type,
                                  Operation<Void> original) {
        if (LiveChatMode.enabled(System.getProperty(LiveChatMode.PROPERTY), list.getServer().usesAuthentication())
                && type.chatType().is(ChatType.CHAT) && !message.hasSignature() && message.filterMask().isEmpty()) {
            LiveChatMode.withMessage(message, () -> original.call(list, message, sender, type));
        } else {
            original.call(list, message, sender, type);
        }
        Component visible = PublicChatText.visible(message, type, ChatType.CHAT);
        if (visible != null) PersistentChat.recordPublicChat(list.getServer(), visible, sender);
    }

    @Inject(method = "sendPlayerChatMessage", at = @At("HEAD"), cancellable = true)
    private void sendLiveChatAsSystem(PlayerChatMessage message, ChatType.Bound type, CallbackInfo ci) {
        if (!LiveChatMode.matches(message) || message.hasSignature() || !message.filterMask().isEmpty()
                || player.isTextFilteringEnabled()) return;
        // Use the recipient-specific decoration already selected by vanilla or Styled Chat.
        player.sendSystemMessage(type.decorate(message.decoratedContent()));
        ci.cancel();
    }
}
