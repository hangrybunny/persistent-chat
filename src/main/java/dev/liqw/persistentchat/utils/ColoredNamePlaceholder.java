package dev.liqw.persistentchat.utils;

import dev.liqw.persistentchat.PersistentChat;
import eu.pb4.placeholders.api.PlaceholderResult;
import eu.pb4.placeholders.api.Placeholders;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Placeholder API integration. Only load this class after checking that Placeholder API is installed. */
public final class ColoredNamePlaceholder {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("persistentchat", "colored_name");

    private ColoredNamePlaceholder() {}

    public static void register() {
        //? >=26 {
        Placeholders.registerServer(ID, (context, argument) -> resolve(context.serverPlayer()));
        //? } else {
        /*Placeholders.register(ID, (context, argument) -> resolve(context.player()));
        *///? }
        PersistentChat.LOGGER.info("Registered placeholder %{}%", ID);
    }

    private static PlaceholderResult resolve(ServerPlayer player) {
        return player == null ? PlaceholderResult.invalid("No player!") : PlaceholderResult.value(coloredName(player));
    }

    // The account name, not getDisplayName(): Styled Chat may build the display name from this placeholder.
    private static Component coloredName(ServerPlayer player) {
        //~ if <=1.21.1 'player.getGameProfile().name()' -> 'player.getGameProfile().getName()'
        String name = player.getGameProfile().name();
        // Same interactivity as vanilla Player.getDisplayName().
        //? >=1.21.11 {
        var click = new ClickEvent.SuggestCommand("/tell " + name + " ");
        var hover = new HoverEvent.ShowEntity(new HoverEvent.EntityTooltipInfo(player.getType(), player.getUUID(), Component.literal(name)));
        //? } else {
        /*var click = new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tell " + name + " ");
        var hover = new HoverEvent(HoverEvent.Action.SHOW_ENTITY, new HoverEvent.EntityTooltipInfo(player.getType(), player.getUUID(), Component.literal(name)));
        *///? }
        return Component.literal(name).withStyle(style -> style.withColor(NameColor.of(name))
                .withClickEvent(click).withHoverEvent(hover).withInsertion(name));
    }
}
