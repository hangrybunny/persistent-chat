package dev.liqw.persistentchat.utils;

import dev.liqw.persistentchat.PersistentChat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.resources.ResourceKey;

import java.lang.reflect.Method;

public final class PublicChatText {
    private PublicChatText() {}

    public static Component visible(PlayerChatMessage message, ChatType.Bound type, ResourceKey<ChatType> expected) {
        if (!type.chatType().is(expected) || !message.filterMask().isEmpty()) return null;
        if (!StyledChat.INSTALLED) return type.decorate(message.decoratedContent());
        // Styled Chat can hide/rewrite the original body. Never fall back to it when installed.
        if (StyledChat.GET_ARG == null || !StyledChat.GET_ARG.getDeclaringClass().isInstance(message)) return null;
        try {
            if (!expected.equals(StyledChat.GET_TYPE.invoke(message))) return null;
            return (Component) StyledChat.GET_ARG.invoke(message, "override");
        } catch (ReflectiveOperationException e) {
            PersistentChat.LOGGER.warn("Could not read Styled Chat's public output; skipping history entry", e);
            return null;
        }
    }

    private static final class StyledChat {
        private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("styledchat");
        private static final Method GET_ARG;
        private static final Method GET_TYPE;

        static {
            Method getArg = null;
            Method getType = null;
            if (FabricLoader.getInstance().getModContainer("styledchat").filter(mod ->
                    mod.getMetadata().getVersion().getFriendlyString().equals("2.14.0+26.3")).isPresent()) {
                try {
                    Class<?> api = Class.forName("eu.pb4.styledchat.ducks.ExtPlayerChatMessage");
                    getType = api.getMethod("styledChat_getType");
                    getArg = api.getMethod("styledChat_getArg", String.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    PersistentChat.LOGGER.warn("Could not initialize Styled Chat history compatibility", e);
                }
            }
            if (INSTALLED && getArg == null) {
                PersistentChat.LOGGER.warn("Unsupported Styled Chat version; skipping player chat history capture");
            }
            GET_ARG = getArg;
            GET_TYPE = getType;
        }
    }
}
