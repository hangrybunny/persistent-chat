package dev.liqw.persistentchat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.liqw.persistentchat.PersistentChat;
import dev.liqw.persistentchat.utils.MissedChatHistory;
import dev.liqw.persistentchat.utils.PublicChatText;
import dev.liqw.persistentchat.utils.VanillaReplay;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Shadow @Final private MinecraftServer server;

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void replayOnJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci,
                              @Share("replay") LocalRef<List<MissedChatHistory.Line>> replay) {
        List<MissedChatHistory.Line> lines = replay.get();
        if (lines == null) lines = PersistentChat.replaySnapshot(server, player);
        for (var line : lines) VanillaReplay.send(server.getPlayerList(), player, line);
    }

    @Inject(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("RETURN"))
    private void recordSystemBroadcast(Component message, boolean overlay, CallbackInfo ci) {
        if (!overlay) PersistentChat.recordPublicChat(server, message, null);
    }

    @Inject(method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/network/chat/ChatType$Bound;)V", at = @At("RETURN"))
    private void recordSay(PlayerChatMessage message, CommandSourceStack source, ChatType.Bound type, CallbackInfo ci) {
        Component visible = PublicChatText.visible(message, type, ChatType.SAY_COMMAND);
        if (visible != null) PersistentChat.recordPublicChat(server, visible, source.getPlayer());
    }

    @WrapOperation(method = "placeNewPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void markJoinNotice(PlayerList list, Component message, boolean overlay, Operation<Void> original,
                                Connection connection, ServerPlayer player, CommonListenerCookie cookie,
                                @Share("replay") LocalRef<List<MissedChatHistory.Line>> replay) {
        // Snapshot before this join's own announcement: vanilla already shows it live, so it is not replayed twice.
        replay.set(PersistentChat.replaySnapshot(server, player));
        original.call(list, message, overlay);
    }
}
