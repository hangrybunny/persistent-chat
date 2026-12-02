package dev.liqw.persistentchat.utils;

public final class LiveChatMode {
    public static final String PROPERTY = "persistent-chat.live-chat-as-system";
    private static final ThreadLocal<Object> MESSAGE = new ThreadLocal<>();

    private LiveChatMode() {}

    public static boolean enabled(String setting, boolean authenticated) {
        return !authenticated && Boolean.parseBoolean(setting);
    }

    public static void withMessage(Object message, Runnable broadcast) {
        Object previous = MESSAGE.get();
        MESSAGE.set(message);
        try {
            broadcast.run();
        } finally {
            if (previous == null) MESSAGE.remove();
            else MESSAGE.set(previous);
        }
    }

    public static boolean matches(Object message) {
        return message != null && MESSAGE.get() == message;
    }
}
