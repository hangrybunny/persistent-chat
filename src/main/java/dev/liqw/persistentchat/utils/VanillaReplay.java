package dev.liqw.persistentchat.utils;

import com.mojang.authlib.GameProfile;
import dev.liqw.persistentchat.mixin.PlayerInfoPacketAccessor;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.ChatTypeDecoration;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameType;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

public final class VanillaReplay {
    private static final ChatTypeDecoration CONTENT = new ChatTypeDecoration("%s",
            List.of(ChatTypeDecoration.Parameter.CONTENT), Style.EMPTY);
    private static final ChatType.Bound REPLAY_CHAT = new ChatType.Bound(
            Holder.direct(new ChatType(CONTENT, CONTENT)), Component.empty(), Optional.empty());

    private VanillaReplay() {}

    public static void send(PlayerList players, ServerPlayer recipient, MissedChatHistory.Line line) {
        String text = ReplayPrefix.format(line.text(), line.recordedAt());
        var author = line.author();
        if (author == null) {
            recipient.sendSystemMessage(Component.literal(text));
            return;
        }

        // Use the original UUID so vanilla still applies blocks, friends-only and account chat rules.
        boolean offline = players.getPlayer(author.id()) == null;
        if (offline) {
            var info = new ClientboundPlayerInfoUpdatePacket(
                    EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER), List.of());
            ((PlayerInfoPacketAccessor) info).persistentChat$setEntries(List.of(
                    new ClientboundPlayerInfoUpdatePacket.Entry(author.id(), new GameProfile(author.id(), author.name()),
                            false, 0, GameType.SURVIVAL, null, /*? >=1.21.11 {*/ false, 0, /*? }*/ null)));
            recipient.connection.send(info);
        }
        // Do not inject unsigned replay into a live secure chat session.
        ServerPlayer sender = players.getPlayer(author.id());
        if (sender == null || sender.getChatSession() == null) {
            recipient.connection.sendPlayerChatMessage(PlayerChatMessage.unsigned(author.id(), text), REPLAY_CHAT);
        }
        if (offline) recipient.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(author.id())));
    }
}
