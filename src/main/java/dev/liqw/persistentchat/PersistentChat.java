package dev.liqw.persistentchat;

import dev.liqw.persistentchat.network.MessageBufferPayload;
import dev.liqw.persistentchat.utils.ColoredNamePlaceholder;
import dev.liqw.persistentchat.utils.MissedChatHistory;
import dev.liqw.persistentchat.utils.VanillaReplay;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class PersistentChat implements ModInitializer {
    public static final String MOD_ID = "persistent-chat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static MissedChatHistory history;
    private static boolean stopping;

    @Override
    public void onInitialize() {
        // Keep decoding older servers' packets on the optional client. This server never sends them.
        //~ if <26 'clientboundPlay()' -> 'playS2C()'
        PayloadTypeRegistry.clientboundPlay().register(MessageBufferPayload.TYPE, MessageBufferPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(PersistentChat::openHistory);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> stopping = true);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> history = null);

        // Placeholder API is optional; its classes are only referenced from ColoredNamePlaceholder.
        if (FabricLoader.getInstance().isModLoaded("placeholder-api")) ColoredNamePlaceholder.register();
    }

    private static void openHistory(MinecraftServer server) {
        stopping = false;
        try {
            history = MissedChatHistory.open(server.getWorldPath(LevelResource.ROOT)
                    .resolve(".persistent-chat").resolve("missed-chat.dat"));
        } catch (IOException e) {
            disableHistory(e);
        }
    }

    public static List<MissedChatHistory.Line> replaySnapshot(MinecraftServer server, ServerPlayer player) {
        if (history == null || stopping || player.getChatVisibility() == ChatVisiblity.HIDDEN) return List.of();
        boolean includePlayerChat = !server.usesAuthentication() && player.getChatVisibility() == ChatVisiblity.FULL && !player.isTextFilteringEnabled();
        return history.latestLines(includePlayerChat);
    }

    public static void recordPublicChat(MinecraftServer server, Component text, ServerPlayer author) {
        if (history == null || stopping || !server.isSameThread()) return;
        String visible = text.getString(2048);
        if (visible.isBlank()) return;
        long now = System.currentTimeMillis();
        try {
            if (author == null) history.appendSystem(visible, now);
            else if (!server.usesAuthentication()) {
                //~ if <=1.21.1 'author.getGameProfile().name()' -> 'author.getGameProfile().getName()'
                history.appendPlayer(visible, new MissedChatHistory.Author(author.getUUID(), author.getGameProfile().name()), now);
            }
        } catch (IOException e) {
            disableHistory(e);
        }
    }

    private static void disableHistory(IOException error) {
        history = null;
        LOGGER.error("Missed chat history disabled for this server session", error);
    }
}
